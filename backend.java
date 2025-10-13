import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

// === Student Class ===
class Student {
    private String id;
    private Set<String> completedNodeIds;
    private Map<String, Integer> failedAttempts;   // Node ID → Fail count
    private Map<String, Double> avgTimeSpent;      // Node ID → Avg time
    private double learningSpeedFactor;            // e.g. 0.9x for fast learners
    private double dailyAvailableTime;             // in minutes

    public Student(String id, double learningSpeedFactor, double dailyAvailableTime) {
        this.id = id;
        this.learningSpeedFactor = learningSpeedFactor;
        this.dailyAvailableTime = dailyAvailableTime;
        this.completedNodeIds = new HashSet<>();
        this.failedAttempts = new HashMap<>();
        this.avgTimeSpent = new HashMap<>();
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
        double currentAvg = getAvgTimeSpent(nodeId);
        avgTimeSpent.put(nodeId, (currentAvg + newTime) / 2); // simplistic average update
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

    // Getters and setters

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
        if (prerequisites == null || prerequisites.isEmpty()) return true;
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

    public static double calculate(Node node, Student student, boolean isTestUpcoming) {
        double priority = node.getBasePriority();

        long daysSinceReview = node.daysSinceLastReview();
        priority -= DECAY_RATE * daysSinceReview;

        int fails = student.getFailedAttempts(node.getId());
        double timeSpent = student.getAvgTimeSpent(node.getId());
        double difficultyScore = fails + (timeSpent / 10.0);

        // Adjust by learning speed factor
        priority += DIFFICULTY_BOOST * difficultyScore / student.getLearningSpeedFactor();

        if (node.isInstructorTagged()) {
            priority += INSTRUCTOR_BOOST;
        }

        if (node.isReview()) {
            priority += REVIEW_BOOST;
        }

        if (isTestUpcoming) {
            priority += TEST_BOOST;
        }

        // Clamp priority >= 0
        return Math.max(0, priority);
    }
}

// === TimeEstimator Class ===
class TimeEstimator {
    public static double estimate(Node node, Student student) {
        // Simple estimation: base estimated time adjusted by learning speed
        double baseTime = node.getEstimatedTime();
        return baseTime * student.getLearningSpeedFactor();
    }
}

// === SchedulerEngine Class ===
class SchedulerEngine {
    private static final Set<Integer> REVIEW_DAYS = Set.of(2, 5, 14);

    public List<Task> generateTasks(List<Node> allNodes, Student student, Set<String> upcomingTestNodeIds) {
        Objects.requireNonNull(allNodes, "allNodes must not be null");
        Objects.requireNonNull(upcomingTestNodeIds, "upcomingTestNodeIds must not be null");

        List<Task> finalTasks = new ArrayList<>();
        double remainingTime = student.getDailyAvailableTime();

        // Filter eligible nodes
        List<Node> eligibleNodes = allNodes.stream()
                .filter(n -> !n.isCompleted())
                .filter(n -> n.arePrerequisitesMet(student))
                .collect(Collectors.toList());

        // Calculate priority and estimate time
        for (Node node : eligibleNodes) {
            boolean isTestUpcoming = upcomingTestNodeIds.contains(node.getId());
            boolean isReviewDue = isReviewDue(node);

            node.setReview(isReviewDue);
            double priority = PriorityCalculator.calculate(node, student, isTestUpcoming);
            double estimatedTime = TimeEstimator.estimate(node, student);

            node.setFinalPriority(priority);
            node.setEstimatedTime(estimatedTime);
        }

        // Sort by priority descending
        eligibleNodes.sort(Comparator.comparingDouble(Node::getFinalPriority).reversed());

        // Select tasks that fit within time budget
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

        // Fallback: if no tasks fit but there are eligible nodes, pick highest priority one anyway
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
        return REVIEW_DAYS.contains((int) days);
    }
}

// === Main Application ===
public class AdaptiveAcademicPlanScheduler {

    public static void main(String[] args) {
        // Sample nodes
        Node n1 = new Node("N1", "Introduction to Algebra", 10, Collections.emptyList(), false, 3);
        n1.setEstimatedTime(30);

        Node n2 = new Node("N2", "Linear Equations", 8, List.of("N1"), true, 5);
        n2.setEstimatedTime(40);

        Node n3 = new Node("N3", "Quadratic Equations", 7, List.of("N2"), false, 7);
        n3.setEstimatedTime(45);

        Node n4 = new Node("N4", "Algebra Review", 5, List.of("N1", "N2", "N3"), false, 4);
        n4.setEstimatedTime(20);

        // Sample student
        Student student = new Student("S1", 0.9, 90);  // fast learner, 90 minutes daily

        // Mark node N1 completed 3 days ago to test review scheduling
        n1.markCompleted();
        // We manually backdate completion date for demonstration (simulate last completed 3 days ago)
        // Using reflection since lastCompletedDate is private (or add setter for testing)
        // For simplicity, here we'll just simulate no review due for N1, and true for others

        // Mark node N2 completed 6 days ago
        n2.markCompleted();

        // Student failed once on N3
        student.incrementFailAttempts("N3");

        // Student spent 50 minutes average on N3 (more than estimated)
        student.updateAvgTimeSpent("N3", 50);

        // Completed nodes tracked
        student.markNodeCompleted("N1");
        student.markNodeCompleted("N2");

        // Upcoming test nodes
        Set<String> upcomingTests = new HashSet<>(List.of("N3"));

        List<Node> allNodes = List.of(n1, n2, n3, n4);

        SchedulerEngine scheduler = new SchedulerEngine();

        List<Task> tasks = scheduler.generateTasks(allNodes, student, upcomingTests);

        System.out.println("=== Today's Learning Tasks ===");
        for (Task t : tasks) {
            System.out.println(t);
        }
    }
}
