
import java.util.*;
import java.util.concurrent.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
@JsonIgnoreProperties(ignoreUnknown = true)
public class ImpArticle {
	public String title;
	public String author;
	public String url;
	public String text;
	public String published;
}
