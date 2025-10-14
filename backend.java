import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

// === Student Class ===
class Student {
    private String id;
    private Set<String> completedNodeIds;
    private Map<String, Integer> failedAttempts;
    private Map<String, Double> avgTimeSpent;
    private Map<String, Integer> timeEntryCounts;
    private Map<String, Double> partialCompletion;
    private Map<String, LocalDate> lastFragmentDate;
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
        this.partialCompletion = new HashMap<>();
        this.lastFragmentDate = new HashMap<>();
    }

    public List<String> getCompletedNodeIds() {
        return new ArrayList<>(completedNodeIds);
    }

    public void markNodeCompleted(String nodeId) {
        completedNodeIds.add(nodeId);
        resetPartialCompletion(nodeId);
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

    public void addPartialCompletion(String nodeId, double completedTime) {
        partialCompletion.put(nodeId,
                completedTime + partialCompletion.getOrDefault(nodeId, 0.0));
    }

    public double getPartialCompletion(String nodeId) {
        return partialCompletion.getOrDefault(nodeId, 0.0);
    }

    public void resetPartialCompletion(String nodeId) {
        partialCompletion.remove(nodeId);
        lastFragmentDate.remove(nodeId);
    }

    public void updateLastFragmentDate(String nodeId) {
        lastFragmentDate.put(nodeId, LocalDate.now());
    }

    public boolean recentlyFragmented(String nodeId, int cooldownDays) {
        LocalDate lastDate = lastFragmentDate.get(nodeId);
        return lastDate != null && ChronoUnit.DAYS.between(lastDate, LocalDate.now()) < cooldownDays;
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
    private boolean isFragmentable;
    private double minFragmentSize = 15.0;

    public Node(String id, String title, double basePriority, List<String> prerequisites,
                boolean instructorTagged, double difficultyScore) {
        this.id = id;
        this.title = title;
        this.basePriority = basePriority;
        this.prerequisites = prerequisites != null ? prerequisites : new ArrayList<>();
        this.instructorTagged = instructorTagged;
        this.difficultyScore = difficultyScore;
        this.estimatedTime = 0.0;
        this.isReview = false;
        this.finalPriority = basePriority;
    }

    public String getId() { return id; }

    public String getTitle() { return title; }

    public double getBasePriority() { return basePriority; }

    public List<String> getPrerequisites() {
        return new ArrayList<>(prerequisites);
    }

    public boolean isCompleted() { return isCompleted; }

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

    public boolean isReview() { return isReview; }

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
        return ChronoUnit.DAYS.between(lastCompletedDate, LocalDate.now());
    }

    public boolean isFragmentable() { return isFragmentable; }

    public void setFragmentable(boolean fragmentable) {
        this.isFragmentable = fragmentable;
    }

    public double getMinFragmentSize() { return minFragmentSize; }

    public void setMinFragmentSize(double minFragmentSize) {
        this.minFragmentSize = minFragmentSize;
    }

    @Override
    public String toString() {
        return "Node{" +
                "id='" + id + '\'' +
                ", title='" + title + '\'' +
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
    private boolean isFragment;
    private double fragmentOfTotalTime;

    public Task(String nodeId, String title, TaskType type, double estimatedTime, double priority,
                boolean isFragment, double fragmentOfTotalTime) {
        this.nodeId = nodeId;
        this.title = title;
        this.type = type;
        this.estimatedTime = estimatedTime;
        this.priority = priority;
        this.isFragment = isFragment;
        this.fragmentOfTotalTime = fragmentOfTotalTime;
    }

    @Override
    public String toString() {
        return String.format("Task[nodeId=%s, title=%s, type=%s, estTime=%.1f, priority=%.2f%s]",
                nodeId, title, type, estimatedTime, priority,
                isFragment ? String.format(" (Fragment of %.1f)", fragmentOfTotalTime) : "");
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

        if (node.isInstructorTagged()) priority += INSTRUCTOR_BOOST;
        if (node.isReview()) priority += REVIEW_BOOST;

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
    private static final double DEFAULT_ESTIMATED_TIME = 30.0;

    public static double estimate(Node node, Student student) {
        double baseTime = node.getEstimatedTime();
        if (baseTime <= 0) {
            baseTime = student.getAvgTimeSpent(node.getId());
            if (baseTime <= 0) baseTime = DEFAULT_ESTIMATED_TIME;
        }
        return baseTime * student.getLearningSpeedFactor();
    }
}

// === SchedulerEngine Class ===
class SchedulerEngine {
    private final Set<Integer> reviewDays;
    private final boolean debug;

    public SchedulerEngine(Set<Integer> reviewDays, boolean debug) {
        this.reviewDays = reviewDays;
        this.debug = debug;
    }

    public void markNodeCompleted(Node node, Student student) {
        node.markCompleted();
        student.markNodeCompleted(node.getId());
        node.setLastCompletedDate(LocalDate.now());
    }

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

            if (debug) {
                System.out.printf("DEBUG: [%s] Priority=%.2f (fails=%d, avgTime=%.1f, isReview=%b, isTest=%b)\n",
                        node.getId(), priority,
                        student.getFailedAttempts(node.getId()),
                        student.getAvgTimeSpent(node.getId()),
                        node.isReview(), daysUntilTestMap.containsKey(node.getId()));
            }
        }

        eligibleNodes.sort(Comparator.comparingDouble(Node::getFinalPriority).reversed());

        for (Node node : eligibleNodes) {
            double totalTime = node.getEstimatedTime();
            double completedTime = student.getPartialCompletion(node.getId());
            double remainingNodeTime = totalTime - completedTime;

            if (remainingNodeTime <= 0) {
                markNodeCompleted(node, student);
                continue;
            }

            if (remainingNodeTime <= remainingTime) {
                finalTasks.add(new Task(node.getId(), node.getTitle(),
                        node.isReview() ? Task.TaskType.REVIEW : Task.TaskType.LEARN,
                        remainingNodeTime, node.getFinalPriority(), completedTime > 0, totalTime));

                remainingTime -= remainingNodeTime;
                markNodeCompleted(node, student);
            } else if (node.isFragmentable() && !student.recentlyFragmented(node.getId(), 1)) {
                double fragmentTime = Math.min(remainingNodeTime, remainingTime);

                if (fragmentTime >= node.getMinFragmentSize()) {
                    finalTasks.add(new Task(node.getId(), node.getTitle(),
                            node.isReview() ? Task.TaskType.REVIEW : Task.TaskType.LEARN,
                            fragmentTime, node.getFinalPriority(), true, totalTime));

                    student.addPartialCompletion(node.getId(), fragmentTime);
                    student.updateLastFragmentDate(node.getId());
                    remainingTime -= fragmentTime;

                    double totalCompleted = student.getPartialCompletion(node.getId());
                    if (totalCompleted >= totalTime) {
                        markNodeCompleted(node, student);
                    }
                }
            }
        }

        return finalTasks;
    }

    private boolean isReviewDue(Node node) {
        long days = node.daysSinceLastReview();
        return reviewDays.stream().anyMatch(d -> days >= d);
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
        n3.setFragmentable(true);
        n3.setMinFragmentSize(15);
        Node n4 = new Node("N4", "Algebra Review", 5, List.of("N1", "N2", "N3"), false, 4);
        n4.setEstimatedTime(20);
        n4.setFragmentable(true);
        n4.setMinFragmentSize(10);

        Student student = new Student("S1", 0.9, 50); // Daily time

        SchedulerEngine scheduler = new SchedulerEngine(Set.of(2, 5, 14), true);
        scheduler.markNodeCompleted(n1, student);
        scheduler.markNodeCompleted(n2, student);

        student.incrementFailAttempts("N3");
        student.updateAvgTimeSpent("N3", 50);

        Map<String, Integer> testSchedule = new HashMap<>();
        testSchedule.put("N3", 2);

        List<Node> allNodes = List.of(n1, n2, n3, n4);

        List<Task> tasks = scheduler.generateTasks(allNodes, student, testSchedule);

        System.out.println("\n=== Today's Learning Tasks ===");
        for (Task t : tasks) {
            System.out.println(t);
        }
    }
}
