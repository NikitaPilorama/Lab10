import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

public class Main {
    private final University university = new University();

    public static void main(String[] args) throws Exception {
        if (System.console() == null)
            System.setOut(new java.io.PrintStream(System.out, true, java.nio.charset.StandardCharsets.UTF_8));
        Main app = new Main();
        System.out.println("Университетская информационная система");
        if (args.length > 0) {
            for (String line : Files.readAllLines(Path.of(args[0]))) app.execute(line);
        } else {
            Scanner input = new Scanner(System.in, System.console() == null ?
                    java.nio.charset.StandardCharsets.UTF_8 : System.console().charset());
            System.out.println("Введите help для справки, exit для выхода.");
            while (input.hasNextLine()) {
                String line = input.nextLine().strip();
                if (line.equals("exit")) break;
                app.execute(line);
            }
        }
    }

    private void execute(String line) {
        if (line.isBlank() || line.startsWith("#")) return;
        String[] a = line.split("\\|", -1);
        Arrays.setAll(a, i -> a[i].strip());
        try {
            int count = switch (a[0]) {
                case "faculty" -> 8;
                case "hire" -> 7;
                case "project" -> 6;
                case "course", "institute" -> 5;
                case "attach", "admin" -> 4;
                case "dean" -> 3;
                case "show", "help" -> 1;
                default -> throw new IllegalArgumentException("Неизвестная команда");
            };
            if (count != a.length || Arrays.stream(a).anyMatch(String::isEmpty))
                throw new IllegalArgumentException("Проверьте поля команды (help)");
            if (university.faculties.isEmpty() && !Set.of("faculty", "help", "show").contains(a[0]))
                throw new IllegalArgumentException("Сначала создайте факультет");
            switch (a[0]) {
                case "faculty" -> university.openFaculty(a[1], a[2], a[3], number(a[4]), a[5], a[6], a[7]);
                case "institute" -> university.addInstitute(a[1], a[2], a[3], number(a[4]));
                case "admin" -> university.addAdmin(number(a[1]), a[2], a[3]);
                case "hire" -> university.hire(number(a[1]), a[2], a[3], a[4], a[5], a[6]);
                case "attach" -> university.attach(number(a[1]), a[2], a[3]);
                case "dean" -> university.appoint(a[1], number(a[2]));
                case "project" -> university.assignProject(number(a[1]), a[2], LocalDate.parse(a[3]),
                        LocalDate.parse(a[4]), number(a[5]));
                case "course" -> university.teach(number(a[1]), number(a[2]), a[3], Double.parseDouble(a[4]));
                case "show" -> { show(); return; }
                case "help" -> {
                    System.out.println("""
                            faculty|факультет|кафедра|адрес|код декана|имя|email|область
                            institute|факультет|кафедра|адрес|код исследователя
                            admin|код|имя|email
                            hire|код|имя|email|область|факультет|кафедра
                            attach|код|факультет|кафедра
                            dean|факультет|код
                            project|код|проект|ГГГГ-ММ-ДД|ГГГГ-ММ-ДД|часы
                            course|код|ID курса|название|часов в неделю
                            show""");
                    return;
                }
            }
            System.out.println("OK  " + line);
        } catch (NumberFormatException | DateTimeParseException e) {
            System.out.println("Ошибка: проверьте числа и даты");
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }

    private int number(String value) { return Integer.parseInt(value); }

    private void show() {
        System.out.println("\nСотрудников: " + university.numberOfEmployees() +
                "    Проектов: " + university.projects.size() + "    Курсов: " + university.courses.size());
        for (Faculty f : university.faculties.values()) {
            System.out.println(f.name + "  /  декан: " + f.dean.name);
            for (Institute i : f.institutes.values()) System.out.println("  " + i.name + " · " + i.address);
        }
        for (Employee e : university.staff.values()) {
            String role = e instanceof Lecturer ? "преподаватель" :
                    e instanceof ResearchAssociate ? "научный сотрудник" : "административный сотрудник";
            System.out.printf("%n%d  %s  ·  %s  ·  %s%n", e.ssNo, e.name, role, e.email);
            if (e instanceof ResearchAssociate r) {
                System.out.println("  Область: " + r.fieldOfStudy + "  /  кафедры: " +
                        String.join(", ", r.institutes.stream().map(i -> i.name).toList()));
                for (Participation p : r.work)
                    System.out.printf("  Проект %s (%s — %s) · %d ч%n", p.project.name, p.project.start, p.project.end, p.hours);
            }
            if (e instanceof Lecturer l)
                for (Course c : l.courses)
                    System.out.printf("  Курс %d · %s · %s ч/нед.%n", c.id, c.name, c.weeklyDuration);
        }
    }
}
