import java.time.LocalDate;
import java.util.*;

class University {
    final Map<Integer, Employee> staff = new LinkedHashMap<>();
    final Map<String, Faculty> faculties = new LinkedHashMap<>();
    final Map<String, Project> projects = new LinkedHashMap<>();
    final Map<Integer, Course> courses = new LinkedHashMap<>();
    int numberOfEmployees() { return staff.size(); }

    private void checkNew(int id) {
        if (staff.containsKey(id)) throw new IllegalArgumentException("Социальный код уже занят");
    }

    private Faculty faculty(String name) {
        Faculty f = faculties.get(name);
        if (f == null) throw new IllegalArgumentException("Факультет не найден");
        return f;
    }

    private ResearchAssociate researcher(int id) {
        if (staff.get(id) instanceof ResearchAssociate r) return r;
        throw new IllegalArgumentException("Научный сотрудник не найден");
    }

    void openFaculty(String title, String unit, String address, int id, String name, String email, String field) {
        if (faculties.containsKey(title)) throw new IllegalArgumentException("Факультет уже есть");
        checkNew(id);
        Institute first = new Institute(unit, address);
        ResearchAssociate dean = new ResearchAssociate(id, name, email, field, first);
        faculties.put(title, new Faculty(title, dean, first));
        staff.put(id, dean);
    }

    void addInstitute(String title, String unit, String address, int id) {
        Faculty f = faculty(title);
        ResearchAssociate r = researcher(id);
        Institute i = new Institute(unit, address);
        if (f.institutes.putIfAbsent(unit, i) != null) throw new IllegalArgumentException("Кафедра уже есть");
        r.attach(i);
    }

    void appoint(String title, int id) {
        Faculty f = faculty(title);
        Employee dean = staff.get(id);
        if (dean == null) throw new IllegalArgumentException("Сотрудник не найден");
        for (Faculty other : faculties.values())
            if (other != f && other.dean == dean) throw new IllegalArgumentException("Уже возглавляет другой факультет");
        f.dean = dean;
    }

    void addAdmin(int id, String name, String email) {
        checkNew(id);
        staff.put(id, new AdministrativeEmployee(id, name, email));
    }

    void hire(int id, String name, String email, String field, String title, String unit) {
        checkNew(id);
        staff.put(id, new ResearchAssociate(id, name, email, field, faculty(title).find(unit)));
    }

    void attach(int id, String title, String unit) {
        researcher(id).attach(faculty(title).find(unit));
    }

    void assignProject(int id, String name, LocalDate start, LocalDate end, int hours) {
        ResearchAssociate r = researcher(id);
        Project p = projects.get(name);
        if (p == null) p = new Project(name, start, end);
        else if (!p.start.equals(start) || !p.end.equals(end))
            throw new IllegalArgumentException("Даты проекта не совпадают");
        r.join(p, hours);
        projects.put(name, p);
    }

    void teach(int id, int code, String name, double weekly) {
        ResearchAssociate r = researcher(id);
        Course c = courses.get(code);
        if (c == null) c = new Course(code, name, weekly);
        else if (!c.name.equals(name) || c.weeklyDuration != weekly)
            throw new IllegalArgumentException("ID занят другим курсом");
        if (r instanceof Lecturer l) l.addCourse(c);
        else {
            Lecturer lecturer = new Lecturer(r, c);
            staff.put(id, lecturer);
            for (Faculty f : faculties.values()) if (f.dean == r) f.dean = lecturer;
        }
        courses.put(code, c);
    }
}

abstract class Employee {
    final int ssNo;
    final String name;
    final String email;
    Employee(int ssNo, String name, String email) {
        if (ssNo <= 0 || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"))
            throw new IllegalArgumentException("Проверьте код и e-mail");
        this.ssNo = ssNo;
        this.name = name;
        this.email = email;
    }
}

class AdministrativeEmployee extends Employee {
    AdministrativeEmployee(int id, String name, String email) {
        super(id, name, email);
    }
}

class ResearchAssociate extends Employee {
    final String fieldOfStudy;
    final Set<Institute> institutes = new LinkedHashSet<>();
    final List<Participation> work = new ArrayList<>();
    ResearchAssociate(int id, String name, String email, String field, Institute first) {
        super(id, name, email);
        fieldOfStudy = field;
        attach(first);
    }

    void attach(Institute i) {
        if (!institutes.add(Objects.requireNonNull(i))) throw new IllegalArgumentException("Уже прикреплён");
    }

    void join(Project project, int hours) {
        for (Participation p : work)
            if (p.project == project) throw new IllegalArgumentException("Уже участвует в проекте");
        work.add(new Participation(project, hours));
    }
}

class Lecturer extends ResearchAssociate {
    final Set<Course> courses = new LinkedHashSet<>();
    Lecturer(ResearchAssociate r, Course first) {
        super(r.ssNo, r.name, r.email, r.fieldOfStudy, r.institutes.iterator().next());
        institutes.addAll(r.institutes);
        work.addAll(r.work);
        addCourse(first);
    }

    void addCourse(Course course) {
        if (!courses.add(course)) throw new IllegalArgumentException("Уже ведёт этот курс");
    }
}

class Faculty {
    final String name;
    Employee dean;
    final Map<String, Institute> institutes = new LinkedHashMap<>();
    Faculty(String name, Employee dean, Institute first) {
        this.name = name;
        this.dean = dean;
        institutes.put(first.name, first);
    }

    Institute find(String unit) {
        Institute i = institutes.get(unit);
        if (i == null) throw new IllegalArgumentException("Кафедра не найдена");
        return i;
    }
}

class Institute {
    final String name;
    final String address;
    Institute(String name, String address) {
        this.name = name;
        this.address = address;
    }
}

class Project {
    final String name;
    final LocalDate start;
    final LocalDate end;
    Project(String name, LocalDate start, LocalDate end) {
        if (end.isBefore(start)) throw new IllegalArgumentException("Окончание раньше начала");
        this.name = name;
        this.start = start;
        this.end = end;
    }
}

    class Participation {
    final Project project;
    final int hours;
    Participation(Project project, int hours) {
        if (hours <= 0) throw new IllegalArgumentException("Часы должны быть положительными");
        this.project = project;
        this.hours = hours;
    }
}

class Course {
    final int id;
    final String name;
    final double weeklyDuration;
    Course(int id, String name, double weekly) {
        if (id <= 0 || !Double.isFinite(weekly) || weekly <= 0)
            throw new IllegalArgumentException("Проверьте ID и часы курса");
        this.id = id;
        this.name = name;
        weeklyDuration = weekly;
    }
}
