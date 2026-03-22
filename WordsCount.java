public class WordsCount implements Comparable<WordsCount> {
	public String word;
	public int count;

	public WordsCount(String word, int count) {
		this.word = word;
		this.count = count;
	}
	@Override
	public int compareTo(WordsCount a) {
		if(this.count > a.count)
			return -1;
		else if (this.count < a.count) {
			return 1;
		}
		else
			return this.word.compareTo(a.word);
	}
}
