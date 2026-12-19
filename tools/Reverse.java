import java.lang.reflect.*;
import java.util.*;
import java.nio.file.*;

class Reverse {
    static String type(Type t) {
        return t.getTypeName().replaceAll("java\\.(lang|time|util)\\.", "");
    }

    static String visibility(int m) {
        return Modifier.isPrivate(m) ? "-" : Modifier.isPublic(m) ? "+" : "~";
    }

    static String signature(Executable e) {
        StringJoiner params = new StringJoiner(", ");
        for (Parameter p : e.getParameters()) params.add(type(p.getParameterizedType()));
        String result = e instanceof Method method ? " : " + type(method.getGenericReturnType()) : "";
        return visibility(e.getModifiers()) + (Modifier.isStatic(e.getModifiers()) ? "{static} " : "")
                + e.getName() + "(" + params + ")" + result;
    }

    public static void main(String[] args) throws Exception {
        StringBuilder uml = new StringBuilder("""
                @startuml
                title Университетская информационная система • классы Java
                skinparam classAttributeIconSize 0
                skinparam nodesep 40
                skinparam ranksep 55
                """);
        List<String> links = Files.readAllLines(Path.of("models/forward_engineering.puml")).stream()
                .filter(s -> s.contains(" -- ") || s.contains(" --> ") || s.contains(" *-- ") || s.contains(" o-- "))
                .toList();
        List<Class<?>> classes = new ArrayList<>();
        try (var files = Files.list(Path.of("out"))) {
            for (Path path : files.sorted().toList()) {
                String file = path.getFileName().toString();
                if (file.endsWith(".class") && !file.contains("$"))
                    classes.add(Class.forName(file.substring(0, file.length() - 6)));
            }
        }
        Set<String> edges = new LinkedHashSet<>();
        for (Class<?> c : classes) {
            String name = c.getSimpleName();
            if (Modifier.isAbstract(c.getModifiers())) uml.append("abstract ");
            uml.append("class ").append(name).append(" {\n");
            if (c.getSuperclass() != Object.class)
                edges.add(c.getSuperclass().getSimpleName() + " <|-- " + name);
            for (Field f : c.getDeclaredFields()) {
                if (f.isSynthetic()) continue;
                String t = type(f.getGenericType());
                uml.append("  ").append(visibility(f.getModifiers()))
                        .append(Modifier.isFinal(f.getModifiers()) ? "final " : "")
                        .append(f.getName()).append(" : ").append(t).append("\n");
                for (Class<?> target : classes) {
                    String other = target.getSimpleName();
                    if (!t.matches(".*\\b" + other + "\\b.*")) continue;
                    edges.add(links.stream().filter(s ->
                            (s.startsWith(name + " ") && s.contains(" " + other)) ||
                            (s.startsWith(other + " ") && s.contains(" " + name)))
                            .findFirst().orElse(name + " --> " + other + " : " + f.getName()));
                }
            }
            List<String> ops = new ArrayList<>();
            for (Constructor<?> ctor : c.getDeclaredConstructors()) ops.add(signature(ctor));
            for (Method method : c.getDeclaredMethods()) if (!method.isSynthetic()) ops.add(signature(method));
            for (String op : ops.stream().sorted().toList()) uml.append("  ").append(op).append("\n");
            uml.append("}\n");
        }
        for (String edge : edges) uml.append(edge).append("\n");
        Files.writeString(Path.of("models/reverse_engineering.puml"), uml.append("@enduml\n"));
    }
}
