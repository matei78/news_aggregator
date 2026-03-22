import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.nio.file.Paths;
import java.util.List;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;

import static java.lang.Thread.sleep;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Tema1 implements Runnable {

	static int THREADS;
	static List<String> JsonFiles = Collections.synchronizedList(new ArrayList<>());
	static List<String> JsonFiles2 = Collections.synchronizedList(new ArrayList<>());
	static Set<String> languages = new HashSet<>();
	static Set<String> categories = new HashSet<>();
	static Set<String> ignored = new HashSet<>();
	static ConcurrentHashMap<String, ImpArticle> articlesHash = new ConcurrentHashMap<>();
	static ConcurrentHashMap<String, List<String>> categoriesHash = new ConcurrentHashMap<>();
	static ConcurrentHashMap<String, List<String>> languagesHash = new ConcurrentHashMap<>();
	static ConcurrentHashMap<String, List<String>> authorHash = new ConcurrentHashMap<>();
	static ConcurrentHashMap<String, Set<String>> wordHash = new ConcurrentHashMap<>();
	static ConcurrentHashMap<String, String> titleHash = new ConcurrentHashMap<>();
	static Set<String> Dups = ConcurrentHashMap.newKeySet();
	static List<Thread> threads = new ArrayList<>();
	static Set<PrintAll> set = new TreeSet<>();
	static Set<WordsCount> set2 = new TreeSet<>();
	static int articlesNumber = 0;
	static boolean titleDuplicatesFound = false;
	static AtomicInteger activeThreads;
	static int finishedPhase1;

	static String runningDir;

	@Override
	public void run() {
		while (true) {
			String f;
			synchronized (JsonFiles2) {
				if (JsonFiles2.isEmpty()) break;
				f = JsonFiles2.remove(0);
			}
			try { processFile2(f); } catch(Exception e) { e.printStackTrace(); }
		}
	}

	static void loadArticles(String filename) throws Exception {
		BufferedReader br = new BufferedReader(new FileReader(filename));
		int N = Integer.parseInt(br.readLine().trim());
		for (int i = 0; i < N; i++) {
			String line = br.readLine().trim();
			JsonFiles.add(line);
		}
		br.close();
	}

	static void loadArticles2(String filename) throws Exception {
		BufferedReader br = new BufferedReader(new FileReader(filename));
		int N = Integer.parseInt(br.readLine().trim());
		for (int i = 0; i < N; i++) {
			String line = br.readLine().trim();
			JsonFiles2.add(line);
		}
		br.close();
	}

	private static List<String> readSimpleFile(String path) throws Exception {

		BufferedReader br = new BufferedReader(new FileReader(path));
		int N = Integer.parseInt(br.readLine().trim());
		List<String> list = new ArrayList<>();

		for (int i = 0; i < N; i++)
			list.add(br.readLine().trim());

		br.close();
		return list;
	}

	static void loadInput(String filename) throws Exception {
		BufferedReader br = new BufferedReader(new FileReader(filename));
		int N = Integer.parseInt(br.readLine().trim());

		String langf = br.readLine().trim();
		String catf = br.readLine().trim();
		String ignf = br.readLine().trim();
		br.close();

		languages = new HashSet<>(readSimpleFile(runningDir + langf));
		categories = new HashSet<>(readSimpleFile(runningDir + catf));
		ignored = new HashSet<>(readSimpleFile(runningDir + ignf));
	}

	static List<Article> parseJSON(String filePath) throws Exception {

		String json = new String(Files.readAllBytes(Paths.get(runningDir + filePath))).trim();

		ObjectMapper mapper = new ObjectMapper();
		return mapper.readValue(json, new TypeReference<List<Article>>() {});
	}

	static void getCategories(Article article) {
		if(!Dups.contains(article.uuid)) {
			for (String category : categories) {
				if (article.categories.contains(category)) {
					categoriesHash.compute(category, (k, v) -> {
						v.add(article.uuid);
						return v;
					});
				}
			}
		}
	}

	static void getLanguages(Article article) {
		if(!Dups.contains(article.uuid)) {
			for (String language : languages) {
				if (article.language.equals(language)) {
					languagesHash.compute(language, (k, v) -> {
						v.add(article.uuid);
						return v;
					});
				}
			}
		}
	}

	static void getAllArticles(Article article) {
		ImpArticle imp = new ImpArticle();
		imp.author = article.author;
		imp.title = article.title;
		imp.text = article.text;
		imp.url = article.url;
		imp.published = article.published;
		ImpArticle old = new ImpArticle();
		old = articlesHash.put(article.uuid, imp);
		if(old != null) {
			Dups.add(article.uuid);
			titleHash.put(old.title, article.uuid);
		}
	}

	static void getAuthor(Article article) {
		if(!Dups.contains(article.uuid)) {
			authorHash.compute(article.author, (k, v) -> {
				if (v == null) {
					v = new ArrayList<>();
				}
				v.add(article.uuid);
				return v;
			});
		}
	}

	static void getKeyWords(Article article) {
		String d = article.text.toLowerCase();
		//String result = d.replaceAll("[^A-Za-z ]", "");
		String[] words = d.split("\\s+");
		for (String word : words) {
			String word1 = word.replaceAll("[^A-Za-z ]", "");
			if(!ignored.contains(word1) && !word1.isEmpty()) { //isempty
				wordHash.compute(word1, (k, v) -> {
					if (v == null) {
						v =  ConcurrentHashMap.newKeySet();
					}
					v.add(article.uuid);
					return v;
				});
			}
		}
	}

	static void processFile(String filePath) throws Exception {
		List<Article> articles = parseJSON(filePath);
		for (Article article : articles) {
			synchronized(Tema1.class) {
				articlesNumber++;
			}
			getAllArticles(article);
		}
	}

	static void processFile2(String filePath) throws Exception {
		List<Article> articles = parseJSON(filePath);
		for (Article article : articles) {
			getCategories(article);
			getLanguages(article);
			getAuthor(article);
			if(article.language.equals("english") && !Dups.contains(article.uuid)) {
				getKeyWords(article);
			}
		}
	}

	static synchronized void checkTitleDups() {
		if(!titleDuplicatesFound) {
			String id;
			for (String key : articlesHash.keySet()) {
				id = titleHash.putIfAbsent(articlesHash.get(key).title, key);
				if (id != null) {
					Dups.add(id);
					Dups.add(key);
				}
			}
			titleDuplicatesFound = true;
		}
	}

	static void removeDups() {
		for(String id : Dups) {
			articlesHash.remove(id);
		}

	}

	static void printAll() {
		for (String key : articlesHash.keySet()) {
			boolean add = set.add(new PrintAll(key, articlesHash.get(key).published, articlesHash.get(key).url));
		}

		try (BufferedWriter writer = new BufferedWriter(new FileWriter("all_articles.txt"))) {

			for (PrintAll p : set) {
				writer.write(p.id + " " + p.date);
				writer.newLine();
			}

			writer.flush();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	static void printCategories() {
		for (String key : categoriesHash.keySet()) {
			if(categories.contains(key) && categoriesHash.get(key).size() > 0) {
				String res = key.replace(",","");
				String result = res.replaceAll("\\s+", "_");
				File file = new File(result + ".txt");
				try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
					List<String> list = new ArrayList<>(categoriesHash.get(key));
					Collections.sort(list);
					for(String id : list) {
						writer.write(id);
						writer.newLine();
					}
				} catch (IOException e) {
					throw new RuntimeException(e);
				}
			}
		}
	}

	static void printLanguages() {
		for (String key : languagesHash.keySet()) {
			if(languages.contains(key) && languagesHash.get(key).size() > 0) {
				File file = new File(key + ".txt");
				try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
					List<String> list = new ArrayList<>(languagesHash.get(key));

					// sortez
					Collections.sort(list);
					for(String id : list) {
						writer.write(id);
						writer.newLine();
					}
				} catch (IOException e) {
					throw new RuntimeException(e);
				}
			}
		}
	}

	static void printWords() {
		for(String key : wordHash.keySet()) {
			if(wordHash.get(key).size() > 0) {
				boolean add = set2.add(new WordsCount(key, wordHash.get(key).size()));
			}
		}
		try (BufferedWriter writer = new BufferedWriter(new FileWriter("keywords_count.txt"))) {


			for (WordsCount p : set2) {
				writer.write(p.word + " " + p.count);
				writer.newLine();
			}

			writer.flush();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	static void printReports() {
		String auth = "Z";
		int max_c = -1;
		try (BufferedWriter writer = new BufferedWriter(new FileWriter("reports.txt"))) {
			writer.write("duplicates_found - " + (articlesNumber - set.size()));
			writer.newLine();
			writer.write("unique_articles - " + set.size());
			writer.newLine();

			for(String key : authorHash.keySet()) {
				if(authorHash.get(key).size() > max_c) {
					max_c = authorHash.get(key).size();
					auth = key;
				}
				if(authorHash.get(key).size() == max_c) {
					if(key.compareTo(auth) < 0)
						auth = key;
				}
			}
			writer.write("best_author - " + auth +  " " + max_c);
			writer.newLine();
			max_c = -1;
			String l = "";
			for (String key : languagesHash.keySet()) {
				if(languagesHash.get(key).size() > max_c) {
					max_c = languagesHash.get(key).size();
					l = key;
				}
				if(languagesHash.get(key).size() == max_c) {
					if(key.compareTo(l) < 0)
						l = key;
				}
			}
			writer.write("top_language - " + l + " " + max_c);
			writer.newLine();
			max_c = -1;
			String c = "";
			for (String key : categoriesHash.keySet()) {
				if(categoriesHash.get(key).size() > max_c) {
					max_c = categoriesHash.get(key).size();
					c = key;
				}
				if(categoriesHash.get(key).size() == max_c) {
					if(key.compareTo(c) < 0)
						c = key;
				}
			}
			writer.write("top_category - " + c.replaceAll("[\\s,]+", "_") + " " + max_c);
			writer.newLine();
			PrintAll f = set.stream().findFirst().orElse(null);
			writer.write("most_recent_article - " + f.date + " " + f.url);
			writer.newLine();

			WordsCount w = set2.stream().findFirst().orElse(null);
			writer.write("top_keyword_en - " + w.word + " " + w.count);
			writer.newLine();

		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}

	public static void main(String[] args) throws Exception {

		if(args.length != 3) {
			System.out.println("Usage: java Tema1 THREADS");
			return;
		}

		THREADS = Integer.parseInt(args[0]);
		finishedPhase1 = THREADS;
		loadArticles(args[1]);
		loadArticles2(args[1]);
		Path path = Paths.get(args[1]);
		Path dir = path.getParent();
		runningDir = dir + "/";
		//System.out.println(dir.toAbsolutePath());
		loadInput(args[2]);
		for (String s : categories) {
			categoriesHash.put(s, new ArrayList<>());
		}
		for (String s : languages) {
			languagesHash.put(s, new ArrayList<>());
		}

		for (int i = 0; i < THREADS; i++) {
			threads.add(new Thread(new Tema1()));
		}

		while (true) {
			String f;
			synchronized (JsonFiles) {
				if (JsonFiles.isEmpty()) break;
				f = JsonFiles.remove(0);
			}
			try { processFile(f); } catch(Exception e) { e.printStackTrace(); }
		}
		checkTitleDups();

		for (Thread thread : threads) {
			thread.start();
		}

		for (Thread t : threads) {
			t.join();
		}
		removeDups();
		printAll();
		printLanguages();
		printCategories();
		printWords();
		printReports();
	}


}