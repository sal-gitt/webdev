import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

// === Student Class ===
class Student {
    private String id;
    private Set<String> completedNodeIds;
    private Map<String, Integer> failedAttempts;   // Node ID → Fail count
    private Map<String, Double> avgTimeSpent;      // Node ID → Avg time
    private Map<String, Integer> timeEntryCounts;  // Node ID → # of time entries
    private double learningSpeedFactor;
    private double dailyAvailableTime;

    public Student(String id, double learningSpeedFactor, double dailyAvailableTime) {
        this.id = id;
        this.learningSpeedFactor = learningSpeedFactor;
        this.dailyAvailableTime = dailyAvailableTime;
        this.completedNodeIds = new HashSet<>();
        this.failedAttempts = new HashMap<>();
        this.avgTimeSpent = new HashMap<>();
        this.timeEntryCounts = new HashMap<>();
    }

    public List<String> getCompletedNodeIds() {
        return new ArrayList<>(completedNodeIds);
    }

    public void markNodeCompleted(String nodeId) {
        completedNodeIds.add(nodeId);
    }

    public int getFailedAttempts(String nodeId) {
        return failedAttempts.getOrDefault(nodeId, 0);
    }

    public void incrementFailAttempts(String nodeId) {
        failedAttempts.put(nodeId, getFailedAttempts(nodeId) + 1);
    }

    public double getAvgTimeSpent(String nodeId) {
        return avgTimeSpent.getOrDefault(nodeId, 0.0);
    }

    public void updateAvgTimeSpent(String nodeId, double newTime) {
        int count = timeEntryCounts.getOrDefault(nodeId, 0);
        double total = getAvgTimeSpent(nodeId) * count;
        double newAvg = (total + newTime) / (count + 1);
        avgTimeSpent.put(nodeId, newAvg);
        timeEntryCounts.put(nodeId, count + 1);
    }

    public double getLearningSpeedFactor() {
        return learningSpeedFactor;
    }

    public double getDailyAvailableTime() {
        return dailyAvailableTime;
    }

    @Override
    public String toString() {
        return "Student{" +
                "id='" + id + '\'' +
                ", completedNodeIds=" + completedNodeIds +
                ", failedAttempts=" + failedAttempts +
                ", avgTimeSpent=" + avgTimeSpent +
                ", learningSpeedFactor=" + learningSpeedFactor +
                ", dailyAvailableTime=" + dailyAvailableTime +
                '}';
    }
}

// === Node Class ===
class Node {
    private String id;
    private String title;
    private double basePriority;
    private List<String> prerequisites;
    private boolean isCompleted;
    private LocalDate lastCompletedDate;
    private boolean instructorTagged;
    private double difficultyScore;
    private double estimatedTime;
    private boolean isReview;
    private double finalPriority;

    public Node(String id, String title, double basePriority, List<String> prerequisites,
                boolean instructorTagged, double difficultyScore) {
        this.id = id;
        this.title = title;
        this.basePriority = basePriority;
        this.prerequisites = prerequisites != null ? prerequisites : new ArrayList<>();
        this.isCompleted = false;
        this.lastCompletedDate = null;
        this.instructorTagged = instructorTagged;
        this.difficultyScore = difficultyScore;
        this.estimatedTime = 0.0;
        this.isReview = false;
        this.finalPriority = basePriority;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public double getBasePriority() {
        return basePriority;
    }

    public List<String> getPrerequisites() {
        return new ArrayList<>(prerequisites);
    }

    public boolean isCompleted() {
        return isCompleted;
    }

    public void markCompleted() {
        this.isCompleted = true;
        this.lastCompletedDate = LocalDate.now();
    }

    public void setLastCompletedDate(LocalDate date) {
        this.lastCompletedDate = date;
    }

    public LocalDate getLastCompletedDate() {
        return lastCompletedDate;
    }

    public boolean isInstructorTagged() {
        return instructorTagged;
    }

    public double getDifficultyScore() {
        return difficultyScore;
    }

    public double getEstimatedTime() {
        return estimatedTime;
    }

    public void setEstimatedTime(double estimatedTime) {
        this.estimatedTime = estimatedTime;
    }

    public boolean isReview() {
        return isReview;
    }

    public void setReview(boolean review) {
        isReview = review;
    }

    public double getFinalPriority() {
        return finalPriority;
    }

    public void setFinalPriority(double finalPriority) {
        this.finalPriority = finalPriority;
    }

    public boolean arePrerequisitesMet(Student student) {
        return student.getCompletedNodeIds().containsAll(prerequisites);
    }

    public long daysSinceLastReview() {
        if (lastCompletedDate == null) return Integer.MAX_VALUE;
        return java.time.temporal.ChronoUnit.DAYS.between(lastCompletedDate, LocalDate.now());
    }

    @Override
    public String toString() {
        return "Node{" +
                "id='" + id + '\'' +
                ", title='" + title + '\'' +
                ", basePriority=" + basePriority +
                ", finalPriority=" + finalPriority +
                ", isCompleted=" + isCompleted +
                ", isReview=" + isReview +
                ", lastCompletedDate=" + lastCompletedDate +
                '}';
    }
}

// === Task Class ===
class Task {
    enum TaskType { LEARN, REVIEW }

    private String nodeId;
    private String title;
    private TaskType type;
    private double estimatedTime;
    private double priority;

    public Task(String nodeId, String title, TaskType type, double estimatedTime, double priority) {
        this.nodeId = nodeId;
        this.title = title;
        this.type = type;
        this.estimatedTime = estimatedTime;
        this.priority = priority;
    }

    public String getNodeId() {
        return nodeId;
    }

    public String getTitle() {
        return title;
    }

    public TaskType getType() {
        return type;
    }

    public double getEstimatedTime() {
        return estimatedTime;
    }

    public double getPriority() {
        return priority;
    }

    @Override
    public String toString() {
        return String.format("Task[nodeId=%s, title=%s, type=%s, estTime=%.1f, priority=%.2f]",
                nodeId, title, type, estimatedTime, priority);
    }
}

// === PriorityCalculator Class ===
class PriorityCalculator {
    private static final double DECAY_RATE = 0.5;
    private static final double DIFFICULTY_BOOST = 2.0;
    private static final double REVIEW_BOOST = 5.0;
    private static final double TEST_BOOST = 4.0;
    private static final double INSTRUCTOR_BOOST = 3.0;

    public static double calculate(Node node, Student student, Map<String, Integer> daysUntilTestMap) {
        double priority = node.getBasePriority();

        long daysSinceReview = node.daysSinceLastReview();
        priority -= DECAY_RATE * daysSinceReview;

        int fails = student.getFailedAttempts(node.getId());
        double timeSpent = student.getAvgTimeSpent(node.getId());
        double difficultyScore = fails + (timeSpent / 10.0);

        priority += DIFFICULTY_BOOST * difficultyScore / student.getLearningSpeedFactor();

        if (node.isInstructorTagged()) {
            priority += INSTRUCTOR_BOOST;
        }

        if (node.isReview()) {
            priority += REVIEW_BOOST;
        }

        if (daysUntilTestMap.containsKey(node.getId())) {
            int daysLeft = daysUntilTestMap.get(node.getId());
            double scaledTestBoost = TEST_BOOST * (1.0 + (7.0 - Math.min(daysLeft, 7)) / 7.0);
            priority += scaledTestBoost;
        }

        return Math.max(0, priority);
    }
}

// === TimeEstimator Class ===
class TimeEstimator {
    public static double estimate(Node node, Student student) {
        return node.getEstimatedTime() * student.getLearningSpeedFactor();
    }
}

// === SchedulerEngine Class ===
class SchedulerEngine {
    private static final Set<Integer> REVIEW_DAYS = Set.of(2, 5, 14);

    public List<Task> generateTasks(List<Node> allNodes, Student student, Map<String, Integer> daysUntilTestMap) {
        List<Task> finalTasks = new ArrayList<>();
        double remainingTime = student.getDailyAvailableTime();

        List<Node> eligibleNodes = allNodes.stream()
                .filter(n -> !n.isCompleted())
                .filter(n -> n.arePrerequisitesMet(student))
                .collect(Collectors.toList());

        for (Node node : eligibleNodes) {
            boolean isReviewDue = isReviewDue(node);
            node.setReview(isReviewDue);

            double priority = PriorityCalculator.calculate(node, student, daysUntilTestMap);
            double estimatedTime = TimeEstimator.estimate(node, student);

            node.setFinalPriority(priority);
            node.setEstimatedTime(estimatedTime);

            // Debug output
            System.out.printf("DEBUG: [%s] Priority=%.2f (fails=%d, avgTime=%.1f, isReview=%b, isTest=%b)\n",
                    node.getId(), priority,
                    student.getFailedAttempts(node.getId()),
                    student.getAvgTimeSpent(node.getId()),
                    node.isReview(), daysUntilTestMap.containsKey(node.getId()));
        }

        eligibleNodes.sort(Comparator.comparingDouble(Node::getFinalPriority).reversed());

        for (Node node : eligibleNodes) {
            if (node.getEstimatedTime() <= remainingTime) {
                finalTasks.add(new Task(
                        node.getId(),
                        node.getTitle(),
                        node.isReview() ? Task.TaskType.REVIEW : Task.TaskType.LEARN,
                        node.getEstimatedTime(),
                        node.getFinalPriority()
                ));
                remainingTime -= node.getEstimatedTime();
            }
        }

        if (finalTasks.isEmpty() && !eligibleNodes.isEmpty()) {
            Node fallback = eligibleNodes.get(0);
            finalTasks.add(new Task(
                    fallback.getId(),
                    fallback.getTitle(),
                    fallback.isReview() ? Task.TaskType.REVIEW : Task.TaskType.LEARN,
                    fallback.getEstimatedTime(),
                    fallback.getFinalPriority()
            ));
        }

        return finalTasks;
    }

    private boolean isReviewDue(Node node) {
        long days = node.daysSinceLastReview();
        return days >= Collections.min(REVIEW_DAYS) && REVIEW_DAYS.contains((int) days);
    }
}

// === Main Application ===
public class AdaptiveAcademicPlanScheduler {
    public static void main(String[] args) {
        Node n1 = new Node("N1", "Introduction to Algebra", 10, Collections.emptyList(), false, 3);
        n1.setEstimatedTime(30);
        Node n2 = new Node("N2", "Linear Equations", 8, List.of("N1"), true, 5);
        n2.setEstimatedTime(40);
        Node n3 = new Node("N3", "Quadratic Equations", 7, List.of("N2"), false, 7);
        n3.setEstimatedTime(45);
        Node n4 = new Node("N4", "Algebra Review", 5, List.of("N1", "N2", "N3"), false, 4);
        n4.setEstimatedTime(20);

        Student student = new Student("S1", 0.9, 90);
        n1.markCompleted();
        n1.setLastCompletedDate(LocalDate.now().minusDays(3));
        n2.markCompleted();
        n2.setLastCompletedDate(LocalDate.now().minusDays(6));
        student.incrementFailAttempts("N3");
        student.updateAvgTimeSpent("N3", 50);
        student.markNodeCompleted("N1");
        student.markNodeCompleted("N2");

        Map<String, Integer> testSchedule = new HashMap<>();
        testSchedule.put("N3", 2); // test in 2 days

        List<Node> allNodes = List.of(n1, n2, n3, n4);

        SchedulerEngine scheduler = new SchedulerEngine();
        List<Task> tasks = scheduler.generateTasks(allNodes, student, testSchedule);

        System.out.println("\n=== Today's Learning Tasks ===");
        for (Task t : tasks) {
            System.out.println(t);
        }
    }
}
