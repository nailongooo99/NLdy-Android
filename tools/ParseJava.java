import java.nio.file.*;
import java.util.*;
import javax.tools.*;
import com.sun.source.util.JavacTask;
class ParseJava {
  public static void main(String[] args) throws Exception {
    var compiler = ToolProvider.getSystemJavaCompiler();
    var diag = new DiagnosticCollector<JavaFileObject>();
    try (var fm = compiler.getStandardFileManager(diag, null, java.nio.charset.StandardCharsets.UTF_8)) {
      var paths = Files.walk(Path.of(args[0])).filter(p -> p.toString().endsWith(".java")).toList();
      var task = (JavacTask)compiler.getTask(null,fm,diag,List.of("-proc:none","-source","8","-Xlint:-options"),null,fm.getJavaFileObjectsFromPaths(paths));
      task.parse();
      long errors = 0;
      for (var d: diag.getDiagnostics()) if (d.getKind() == Diagnostic.Kind.ERROR) { System.err.println(d); errors++; }
      System.out.println("Parsed "+paths.size()+" Java files, syntax errors: "+errors);
      if (errors != 0) System.exit(1);
    }
  }
}
