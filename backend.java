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
    private LocalDate testDate;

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

    // New test date related methods
    public void setTestDate(LocalDate date) {
        this.testDate = date;
    }

    public Optional<Integer> getDaysUntilTest() {
        if (testDate == null) return Optional.empty();
        return Optional.of((int) ChronoUnit.DAYS.between(LocalDate.now(), testDate));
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

    // Overloaded method to support Node's internal testDate (preferred)
    public static double calculate(Node node, Student student) {
        double priority = node.getBasePriority();

        long daysSinceReview = node.daysSinceLastReview();
        priority -= DECAY_RATE * daysSinceReview;

        int fails = student.getFailedAttempts(node.getId());
        double timeSpent = student.getAvgTimeSpent(node.getId());
        double difficultyScore = fails + (timeSpent / 10.0);

        priority += DIFFICULTY_BOOST * difficultyScore / student.getLearningSpeedFactor();

        if (node.isInstructorTagged()) priority += INSTRUCTOR_BOOST;
        if (node.isReview()) priority += REVIEW_BOOST;

        node.getDaysUntilTest().ifPresent(daysLeft -> {
            double scaledTestBoost = TEST_BOOST * (1.0 + (7.0 - Math.min(daysLeft, 7)) / 7.0);
            priority += scaledTestBoost;
        });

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

        // Add difficulty scaling
        baseTime *= (1 + node.getDifficultyScore() * 0.05);

        return baseTime * student.getLearningSpeedFactor();
    }
}

// === SchedulerEngine Class ===
class SchedulerEngine {
    private final Map<Integer, Double> reviewScheduleWeights;
    private final boolean debug;
    private int fragmentationCooldownDays = 1;

    public SchedulerEngine(Map<Integer, Double> reviewScheduleWeights, boolean debug) {
        this.reviewScheduleWeights = reviewScheduleWeights;
        this.debug = debug;
    }

    public void setFragmentationCooldownDays(int days) {
        this.fragmentationCooldownDays = days;
    }

    public void markNodeCompleted(Node node, Student student) {
        node.markCompleted();
        student.markNodeCompleted(node.getId());
        node.setLastCompletedDate(LocalDate.now());
        if (debug) {
            System.out.printf("Node %s marked completed.\n", node.getId());
        }
    }

    public double getReviewWeightForDay(long days) {
        return reviewScheduleWeights.getOrDefault((int) days, 1.0);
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

            double priority = PriorityCalculator.calculate(node, student);
            double estimatedTime = TimeEstimator.estimate(node, student);

            // Modify priority with review weight if applicable
            if (isReviewDue) {
                double reviewWeight = getReviewWeightForDay(node.daysSinceLastReview());
                priority += reviewWeight * 2.0; // Optional boost proportional to weight
            }

            node.setFinalPriority(priority);
            node.setEstimatedTime(estimatedTime);

            if (debug) {
                System.out.printf("DEBUG: [%s] Priority=%.2f (fails=%d, avgTime=%.1f, isReview=%b, testDue=%b)\n",
                        node.getId(), priority,
                        student.getFailedAttempts(node.getId()),
                        student.getAvgTimeSpent(node.getId()),
                        node.isReview(), node.getDaysUntilTest().isPresent());
            }
        }

        eligibleNodes.sort(Comparator.comparingDouble(Node::getFinalPriority).reversed());

        for (Node node : eligibleNodes) {
            if (remainingTime <= 0) break;

            // Handle fragmentation if node allows and time is insufficient
            if (node.isFragmentable() && estimatedTimeExceedsRemaining(node, remainingTime, student)) {
                if (!student.recentlyFragmented(node.getId(), fragmentationCooldownDays)) {
                    List<Task> fragments = fragmentNode(node, remainingTime, student);
                    finalTasks.addAll(fragments);
                    student.updateLastFragmentDate(node.getId());
                    remainingTime = 0;
                    if (debug) {
                        System.out.printf("DEBUG: Node %s fragmented into %d tasks\n", node.getId(), fragments.size());
                    }
                } else {
                    // Cannot fragment due to cooldown, skip node or schedule whole task if fits
                    if (node.getEstimatedTime() <= remainingTime) {
                        finalTasks.add(createTaskFromNode(node, false));
                        remainingTime -= node.getEstimatedTime();
                    }
                }
            } else {
                if (node.getEstimatedTime() <= remainingTime) {
                    finalTasks.add(createTaskFromNode(node, false));
                    remainingTime -= node.getEstimatedTime();
                }
            }
        }

        if (debug) {
            System.out.printf("DEBUG: Scheduled %d tasks, total time used %.1f / %.1f\n",
                    finalTasks.size(), student.getDailyAvailableTime() - remainingTime, student.getDailyAvailableTime());
        }

        return finalTasks;
    }

    private boolean isReviewDue(Node node) {
        long daysSinceReview = node.daysSinceLastReview();
        return reviewScheduleWeights.containsKey((int) daysSinceReview);
    }

    private boolean estimatedTimeExceedsRemaining(Node node, double remainingTime, Student student) {
        return node.getEstimatedTime() > remainingTime && node.getEstimatedTime() > student.getDailyAvailableTime() * 0.5;
    }

    private List<Task> fragmentNode(Node node, double remainingTime, Student student) {
        List<Task> fragments = new ArrayList<>();
        double minFragmentSize = node.getMinFragmentSize();
        double estimatedTime = node.getEstimatedTime();

        // Ensure we don't fragment below min size
        double fragmentTime = Math.max(minFragmentSize, remainingTime);
        if (fragmentTime >= estimatedTime) {
            // No need to fragment, just one full task
            fragments.add(createTaskFromNode(node, false));
            return fragments;
        }

        // Create a fragment task
        Task fragment = new Task(
                node.getId(),
                node.getTitle() + " (Fragment)",
                node.isReview() ? Task.TaskType.REVIEW : Task.TaskType.LEARN,
                fragmentTime,
                node.getFinalPriority(),
                true,
                estimatedTime
        );

        fragments.add(fragment);
        student.addPartialCompletion(node.getId(), fragmentTime);

        return fragments;
    }

    private Task createTaskFromNode(Node node, boolean isFragment) {
        return new Task(
                node.getId(),
                node.getTitle(),
                node.isReview() ? Task.TaskType.REVIEW : Task.TaskType.LEARN,
                node.getEstimatedTime(),
                node.getFinalPriority(),
                isFragment,
                node.getEstimatedTime()
        );
    }
}

// === Usage Example ===
public class AdaptiveScheduler {
    public static void main(String[] args) {
        // Sample review schedule weights (days since last review -> weight)
        Map<Integer, Double> reviewScheduleWeights = new HashMap<>();
        reviewScheduleWeights.put(1, 1.5);
        reviewScheduleWeights.put(3, 1.2);
        reviewScheduleWeights.put(7, 1.0);
        reviewScheduleWeights.put(14, 0.8);

        boolean debug = true;
        SchedulerEngine scheduler = new SchedulerEngine(reviewScheduleWeights, debug);

        Student student = new Student("student1", 1.0, 90.0);

        List<Node> nodes = new ArrayList<>();
        Node node1 = new Node("N1", "Intro to Algebra", 5.0, List.of(), true, 3);
        node1.setEstimatedTime(45);
        node1.setLastCompletedDate(LocalDate.now().minusDays(8));
        node1.setFragmentable(true);

        Node node2 = new Node("N2", "Linear Equations", 6.0, List.of("N1"), false, 4);
        node2.setEstimatedTime(60);

        Node node3 = new Node("N3", "Review Algebra", 4.0, List.of("N1", "N2"), false, 2);
        node3.setLastCompletedDate(LocalDate.now().minusDays(3));
        node3.setReview(true);
        node3.setEstimatedTime(30);

        // Set test dates
        node2.setTestDate(LocalDate.now().plusDays(5));

        nodes.add(node1);
        nodes.add(node2);
        nodes.add(node3);

        // Example failed attempts and time spent updates
        student.incrementFailAttempts("N1");
        student.updateAvgTimeSpent("N1", 50);
        student.updateAvgTimeSpent("N2", 55);

        List<Task> tasks = scheduler.generateTasks(nodes, student, new HashMap<>());

        System.out.println("\nScheduled tasks:");
        tasks.forEach(System.out::println);
    }
}
