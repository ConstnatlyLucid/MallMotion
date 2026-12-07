import javax.tools.*;
import com.sun.source.util.JavacTask;
import java.io.File;
import java.util.*;

public class ParseCheck {
    public static void main(String[] args) throws Exception {
        JavaCompiler c = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diags = new DiagnosticCollector<>();
        StandardJavaFileManager fm = c.getStandardFileManager(diags, null, null);
        List<File> files = new ArrayList<>();
        for (String a : args) files.add(new File(a));
        JavacTask task = (JavacTask) c.getTask(null, fm, diags, List.of("-proc:none"), null, fm.getJavaFileObjectsFromFiles(files));
        task.parse();
        int errors = 0;
        for (Diagnostic<? extends JavaFileObject> d : diags.getDiagnostics()) {
            if (d.getKind() == Diagnostic.Kind.ERROR) { errors++; System.out.println(d); }
        }
        System.out.println("parsed " + files.size() + " files, syntax errors: " + errors);
    }
}
