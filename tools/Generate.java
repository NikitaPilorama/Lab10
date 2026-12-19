import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

class Generate {
    public static void main(String[] args) throws Exception {
        String model = Files.readString(Path.of("models/forward_engineering.puml"));
        Path file = Path.of("src/Domain.java");
        String old = Files.exists(file) ? Files.readString(file) : "";
        StringBuilder code = new StringBuilder("import java.time.LocalDate;\nimport java.util.*;\n");
        Matcher classes = Pattern.compile("(?m)^((?:abstract )?class (\\w+)) \\{([^}]*)}").matcher(model);
        while (classes.find()) {
            String name = classes.group(2);
            Matcher parent = Pattern.compile("(?m)^(\\w+) <\\|-- " + name + "$").matcher(model);
            code.append("\n").append(classes.group(1));
            if (parent.find()) code.append(" extends ").append(parent.group(1));
            code.append(" {\n");
            for (String line : classes.group(3).lines().toList()) {
                if (line.isBlank()) continue;
                String field = line.trim().substring(1);
                String init = field.startsWith("final Map<") ? " = new LinkedHashMap<>()" :
                              field.startsWith("final List<") ? " = new ArrayList<>()" :
                              field.startsWith("final Set<") ? " = new LinkedHashSet<>()" : "";
                code.append("    ").append(field).append(init).append(";\n");
            }
            // Сохраняем операции начиная с первого метода или конструктора класса.
            Matcher body = Pattern.compile("(?ms)^\\h*(?:abstract )?class " + name
                    + "\\b[^\\{]*\\{\\R(.*?)^\\}").matcher(old);
            if (body.find()) {
                String members = body.group(1);
                Matcher method = Pattern.compile("(?m)^\\h+[^=;\\r\\n]+\\(").matcher(members);
                if (!method.find()) throw new IllegalStateException("Нет методов в " + name);
                code.append(members.substring(method.start()).stripTrailing());
            }
            code.append("\n}\n");
        }
        Files.createDirectories(file.getParent());
        Files.writeString(file, code);
    }
}
