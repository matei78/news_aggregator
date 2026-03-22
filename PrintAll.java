public class PrintAll implements Comparable<PrintAll>{
	public String id;
	public String date;
	public String url;

	public PrintAll(String key, String d,  String url) {
		id = key;
		date = d;
		this.url = url;
	}

	@Override
	public int compareTo(PrintAll other) {
		if(this.date.compareTo(other.date)==0) {
			return this.id.compareTo(other.id);
			//return other.id.compareTo(this.id);
		}
		//return this.date.compareTo(other.date);
		return other.date.compareTo(this.date);
	}
}
