import com.example.waterpipe.domain.tracing.*;
import java.util.*;

/** Export the existing Android tracing data without changing its geometry. */
public final class ExportGlyphs {
    static String str(String s) { return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""; }
    static String letters(List<Letter> letters) {
        StringJoiner out = new StringJoiner(",", "[", "]");
        for (Letter l : letters) {
            StringJoiner paths = new StringJoiner(",", "[", "]");
            for (TraceLevel stroke : l.getStrokes()) {
                StringJoiner pts = new StringJoiner(",", "[", "]");
                for (Pt p : stroke.getWaypoints()) pts.add("[" + p.getX() + "," + p.getY() + "]");
                paths.add(pts.toString());
            }
            out.add("{\"label\":" + str(l.getLabel()) + ",\"speech\":" + str(l.getSpeech()) + ",\"strokes\":" + paths + "}");
        }
        return out.toString();
    }
    public static void main(String[] args) {
        List<Letter> nums = new ArrayList<>();
        for (int n = 1; n <= 20; n++) nums.add(Numbers.INSTANCE.byNumber(n));
        System.out.println("{\"abc\":" + letters(Letters.INSTANCE.getAll()) + ",\"thai\":" + letters(ThaiLetters.INSTANCE.getAll()) + ",\"numbers\":" + letters(nums) + "}");
    }
}
