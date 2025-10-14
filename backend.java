import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class AdaptiveScheduler {

    // ------------------ Student -------------------
    public static class Student {
        private String id;
        private Map<String, Double> avgTimeSpent;          // avg time per nodeId
        private Map<String, Integer> failAttempts;         // failed attempts per nodeId
        private Map<String, Double> partialCompletion;     // partial completed time per nodeId
        private Map<String, LocalDate> lastFragmentDates;  // last fragment date per nodeId
        private double learningSpeedFactor = 1.0;          // dynamic adjustment factor (1.0 = baseline)
        private double dailyAvailableTime;                  // total available study time per day (minutes)

        public Student(String id, double dailyAvailableTime) {
            this.id = id;
            this.dailyAvailableTime = dailyAvailableTime;
            this.avgTimeSpent = new HashMap<>();
            this.failAttempts = new HashMap<>();
            this.partialCompletion = new HashMap<>();
            this.lastFragmentDates = new HashMap<>();
        }

        public double getLearningSpeedFactor() {
            return learningSpeedFactor;
        }

        public double getDailyAvailableTime() {
            return dailyAvailableTime;
        }

        public void setDailyAvailableTime(double dailyAvailableTime) {
            this.dailyAvailableTime = dailyAvailableTime;
        }

        public double getAvgTimeSpent(String nodeId) {
            return avgTimeSpent.getOrDefault(nodeId, 0.0);
        }

        public void updateAvgTimeSpent(String nodeId, double newTime) {
    double alpha = 0.3;
    double oldAvg = avgTimeSpent.getOrDefault(nodeId, 0.0);
    if (oldAvg == 0.0) {
        avgTimeSpent.put(nodeId, newTime);
    } else {
        double updatedAvg = oldAvg * (1 - alpha) + newTime * alpha;
        avgTimeSpent.put(nodeId, updatedAvg);
    }
}
        public int getFailedAttempts(String nodeId) {
            return failAttempts.getOrDefault(nodeId, 0);
        }

        public void incrementFailAttempts(String nodeId) {
            failAttempts.put(nodeId, getFailedAttempts(nodeId) + 1);
        }

        public double getPartialCompletion(String nodeId) {
            return partialCompletion.getOrDefault(nodeId, 0.0);
        }

        public void updatePartialCompletion(String nodeId, double timeSpent) {
            partialCompletion.put(nodeId, getPartialCompletion(nodeId) + timeSpent);
        }

        public void resetPartialCompletion(String nodeId) {
            partialCompletion.remove(nodeId);
        }

        public boolean hasPartialFragment(String nodeId) {
            return partialCompletion.containsKey(nodeId) && getPartialCompletion(nodeId) > 0;
        }

        public double getRemainingTime(String nodeId, double estimatedTime) {
            return estimatedTime - getPartialCompletion(nodeId);
        }

        public LocalDate getLastFragmentDate(String nodeId) {
            return lastFragmentDates.getOrDefault(nodeId, LocalDate.MIN);
        }

        public void updateLastFragmentDate(String nodeId) {
            lastFragmentDates.put(nodeId, LocalDate.now());
        }

        public boolean recentlyFragmented(String nodeId, int cooldownDays) {
            LocalDate last = getLastFragmentDate(nodeId);
            return last.plusDays(cooldownDays).isAfter(LocalDate.now());
        }

        public void adjustLearningSpeed(double actualToEstimatedRatio) {
            actualToEstimatedRatio = Math.max(0.5, Math.min(2.0, actualToEstimatedRatio)); // clamp ratio
            double adjustmentStep = 0.1;

            if (actualToEstimatedRatio > 1.05) {
                learningSpeedFactor = Math.min(2.0, learningSpeedFactor + adjustmentStep);
            } else if (actualToEstimatedRatio < 0.95) {
                learningSpeedFactor = Math.max(0.5, learningSpeedFactor - adjustmentStep);
            }
        }

        public String getId() {
            return id;
        }
    }

    // ------------------ Node -------------------
    public static class Node {
        private String id;
        private List<String> prerequisites;
        private double basePriority;
        private boolean completed;
        private boolean review;
        private boolean instructorTagged;
        private double estimatedTime;     // in minutes (updated dynamically)
        private LocalDate lastReviewDate;
        private Integer daysUntilTest;    // nullable; days until next test for this node
        private boolean fragmentable;
        private String topic;     // for interleaving
        private double baseEstimatedTime;

        private double finalPriority;    // computed after calculation

        public Node(String id, List<String> prerequisites, double basePriority, boolean fragmentable, String topic, double baseEstimatedTime) {
            this.id = id;
            this.prerequisites = prerequisites;
            this.basePriority = basePriority;
            this.completed = false;
            this.review = false;
            this.instructorTagged = false;
            this.estimatedTime = 0.0;
            this.lastReviewDate = LocalDate.MIN;
            this.daysUntilTest = null;
            this.fragmentable = fragmentable;
            this.topic = topic;
            this.baseEstimatedTime = baseEstimatedTime;
        }

        public String getId() {
            return id;
        }

        public List<String> getPrerequisites() {
            return prerequisites;
        }

        public double getBasePriority() {
            return basePriority;
        }

        public boolean isCompleted() {
            return completed;
        }

        public void setCompleted(boolean completed) {
            this.completed = completed;
        }

        public boolean isReview() {
            return review;
        }

        public void setReview(boolean review) {
            this.review = review;
        }

        public boolean isInstructorTagged() {
            return instructorTagged;
        }

        public void setInstructorTagged(boolean instructorTagged) {
            this.instructorTagged = instructorTagged;
        }

        public double getEstimatedTime() {
            return estimatedTime;
        }

        public void setEstimatedTime(double estimatedTime) {
            this.estimatedTime = estimatedTime;
        }

        public LocalDate getLastReviewDate() {
            return lastReviewDate;
        }

        public void setLastReviewDate(LocalDate lastReviewDate) {
            this.lastReviewDate = lastReviewDate;
        }

        public Optional<Integer> getDaysUntilTest() {
            return Optional.ofNullable(daysUntilTest);
        }

        public void setDaysUntilTest(Integer daysUntilTest) {
            this.daysUntilTest = daysUntilTest;
        }

        public boolean isFragmentable() {
            return fragmentable;
        }

        public String getTopic() {
            return topic != null ? topic : "General";
        }

        public void setTopic(String topic) {
            this.topic = topic;
        }

        public boolean arePrerequisitesMet(Student student, List<Node> allNodes) {
    for (String prereqId : prerequisites) {
        Node prereqNode = null;
        for (Node n : allNodes) {
            if (n.getId().equals(prereqId)) {
                prereqNode = n;
                break;
            }
        }
        if (prereqNode != null && !prereqNode.isCompleted()) {
            if (!student.hasPartialFragment(prereqId) && student.getFailedAttempts(prereqId) == 0) {
                return false;
            }
        }
    }
    return true;
}
        public long daysSinceLastReview() {
            return ChronoUnit.DAYS.between(lastReviewDate, LocalDate.now());
        }

        public void setFinalPriority(double priority) {
            this.finalPriority = priority;
        }

        public double getFinalPriority() {
            return finalPriority;
        }
    }

    // ------------------ PriorityCalculator -------------------
    public static class PriorityCalculator {
        public static final double DIFFICULTY_BOOST = 1.5;
        public static final double INSTRUCTOR_BOOST = 2.0;
        public static final double REVIEW_BOOST = 1.0;
        public static final double TEST_BOOST = 3.0;

        public static double calculate(Node node, Student student) {
            double priority = node.getBasePriority();

            long daysSinceReview = node.daysSinceLastReview();
            double decayConstant = 0.1; // Exponential decay parameter
            priority *= Math.exp(-decayConstant * daysSinceReview);

            int fails = student.getFailedAttempts(node.getId());
            double timeSpent = student.getAvgTimeSpent(node.getId());
            double difficultyScore = fails + (timeSpent / 10.0);

            priority += DIFFICULTY_BOOST * difficultyScore / student.getLearningSpeedFactor();

            if (node.isInstructorTagged()) priority += INSTRUCTOR_BOOST;
            if (node.isReview()) priority += REVIEW_BOOST;

            Optional<Integer> daysUntilTestOpt = node.getDaysUntilTest();
            if (daysUntilTestOpt.isPresent()) {
                int daysLeft = daysUntilTestOpt.get();
                double scaledTestBoost = TEST_BOOST * (1.0 + (7.0 - Math.min(daysLeft, 7)) / 7.0);
                priority += scaledTestBoost;
            }

            // Boost priority if partially completed
            if (student.hasPartialFragment(node.getId())) {
                priority += 3.0;
            }

            return Math.max(0, priority);
        }
    }

    // ------------------ Task -------------------
    public static class Task {
        private final String nodeId;
        private final double estimatedDuration; // in minutes
        private final boolean isFragment;

        public Task(String nodeId, double estimatedDuration, boolean isFragment) {
            this.nodeId = nodeId;
            this.estimatedDuration = estimatedDuration;
            this.isFragment = isFragment;
        }

        public String getNodeId() {
            return nodeId;
        }

        public double getEstimatedDuration() {
            return estimatedDuration;
        }

        public boolean isFragment() {
            return isFragment;
        }
    }

    // ------------------ SchedulerEngine -------------------
    public static class SchedulerEngine {
        private static final double PRIORITY_THRESHOLD = 1.0;
        private static final int FRAGMENTATION_COOLDOWN_DAYS = 7; // cooldown between fragmentations

        private boolean debug = false;

        public SchedulerEngine(boolean debug) {
            this.debug = debug;
        }

        public List<Task> generateTasks(List<Node> allNodes, Student student) {
            List<Task> finalTasks = new ArrayList<>();
            double remainingTime = student.getDailyAvailableTime();

            // Filter eligible nodes
            List<Node> eligibleNodes = new ArrayList<>();
            for (Node n : allNodes) {
                if (!n.isCompleted() && n.arePrerequisitesMet(student)) {
                    eligibleNodes.add(n);
                }
            }

            // Partial fragment nodes first
            List<Node> partialNodes = new ArrayList<>();
            for (Node n : eligibleNodes) {
                if (student.hasPartialFragment(n.getId())) partialNodes.add(n);
            }
            eligibleNodes.removeAll(partialNodes);
            eligibleNodes.addAll(0, partialNodes);

            // Calculate priorities & estimated times
            for (Node node : eligibleNodes) {
                boolean isReviewDue = isReviewDue(node);
                node.setReview(isReviewDue);

                double priority = PriorityCalculator.calculate(node, student);

                if (priority < PRIORITY_THRESHOLD) {
                    if (debug) System.out.printf("Skipping %s due to low priority %.2f%n", node.getId(), priority);
                    continue;
                }

                if (isReviewDue) {
                    double reviewWeight = getReviewWeightForDay(node.daysSinceLastReview());
                    priority += reviewWeight * 2.0;
                }

                if (node.getDaysUntilTest().isPresent() && node.getDaysUntilTest().get() <= 7) {
                    for (String prereqId : node.getPrerequisites()) {
                        Node prereqNode = findNodeById(prereqId, allNodes);
                        if (prereqNode != null && !prereqNode.isCompleted()) {
                            double prereqPriority = PriorityCalculator.calculate(prereqNode, student);
                            prereqPriority += PriorityCalculator.TEST_BOOST / 2;
                            prereqNode.setFinalPriority(prereqPriority);
                        }
                    }
                }

                node.setFinalPriority(priority);

                double estimatedTime = estimateTime(node, student);
                node.setEstimatedTime(estimatedTime);
            }

            eligibleNodes.sort(Comparator.comparingDouble(Node::getFinalPriority).reversed());

            // Interleaving by topic
            Map<String, Queue<Node>> topicQueues = new HashMap<>();
            for (Node n : eligibleNodes) {
                topicQueues.computeIfAbsent(n.getTopic(), k -> new LinkedList<>()).add(n);
            }

            while (remainingTime > 0 && !topicQueues.isEmpty()) {
                Iterator<Map.Entry<String, Queue<Node>>> it = topicQueues.entrySet().iterator();
                boolean madeProgress = false;

                while (it.hasNext() && remainingTime > 0) {
                    Map.Entry<String, Queue<Node>> entry = it.next();
                    Queue<Node> queue = entry.getValue();

                    if (queue.isEmpty()) {
                        it.remove();
                        continue;
                    }

                    Node node = queue.peek();

                    double nodeRemainingTime = student.hasPartialFragment(node.getId())
                            ? student.getRemainingTime(node.getId(), node.getEstimatedTime())
                            : node.getEstimatedTime();

                    if (node.isFragmentable() && nodeRemainingTime > remainingTime
        && nodeRemainingTime > student.getDailyAvailableTime() * 0.5) {

    if (!student.recentlyFragmented(node.getId(), FRAGMENTATION_COOLDOWN_DAYS)) {
        List<Task> fragments = fragmentNode(node, remainingTime, student);
        for (Task fragment : fragments) {
            if (fragment.getEstimatedDuration() <= remainingTime) {
                finalTasks.add(fragment);
                remainingTime -= fragment.getEstimatedDuration();
            } else {
                break;
            }
        }
        student.updateLastFragmentDate(node.getId());
        if (debug) {
            System.out.printf("DEBUG: Node %s fragmented into %d tasks%n", node.getId(), fragments.size());
        }
        queue.poll();
        madeProgress = true;
        }
             else {
                            if (nodeRemainingTime <= remainingTime) {
                                finalTasks.add(createTaskFromNode(node, false));
                                remainingTime -= nodeRemainingTime;
                                queue.poll();
                                madeProgress = true;
                            } else {
                                queue.add(queue.poll()); // move to end
                            }
                        }
                    } else {
                        if (nodeRemainingTime <= remainingTime) {
                            finalTasks.add(createTaskFromNode(node, false));
                            remainingTime -= nodeRemainingTime;
                            queue.poll();
                            madeProgress = true;
                        } else {
                            queue.add(queue.poll()); // move to end
                        }
                    }
                }

                if (!madeProgress) break;
            }

            if (debug) {
                System.out.println("Final scheduled tasks:");
                for (Task t : finalTasks) {
                    System.out.printf("Task: %s, Time: %.2f, Fragment: %b%n", t.getNodeId(), t.getEstimatedDuration(), t.isFragment());
                }
            }

            return finalTasks;
        }

        private Node findNodeById(String id, List<Node> nodes) {
            for (Node n : nodes) if (n.getId().equals(id)) return n;
            return null;
        }

        private double estimateTime(Node node, Student student) {
            double base = node.baseEstimatedTime;// dummy base estimate, tune as needed
            double avg = student.getAvgTimeSpent(node.getId());
            double estimate = avg > 0 ? avg : base;
            return estimate / student.getLearningSpeedFactor();
        }

        private boolean isReviewDue(Node node) {
            long daysSince = node.daysSinceLastReview();
            return daysSince > 7; // simple 7-day review cycle
        }

        private double getReviewWeightForDay(long days) {
            return Math.min(3.0, days / 7.0);
        }

        private List<Task> fragmentNode(Node node, double availableTime, Student student) {
            List<Task> fragments = new ArrayList<>();
            double estimatedTime = node.getEstimatedTime();
            double maxFragment = Math.min(availableTime, estimatedTime * 0.5);

            int numFragments = (int) Math.ceil(estimatedTime / maxFragment);
            for (int i = 0; i < numFragments; i++) {
                double fragTime = (i == numFragments - 1) ? estimatedTime - i * maxFragment : maxFragment;
                Task fragmentTask = new Task(node.getId(), fragTime, true);
                fragments.add(fragmentTask);
            }
            return fragments;
        }

        private Task createTaskFromNode(Node node, boolean isFragment) {
            return new Task(node.getId(), node.getEstimatedTime(), isFragment);
        }
    }

    // ------------- Example main method to test -----------------
    public static void main(String[] args) {
        Student student = new Student("S1", 90); // 90 minutes available
        Node node1 = new Node("N1", List.of(), 5.0, true, "Math", 30.0);
        Node node2 = new Node("N2", List.of("N1"), 3.0, false, "Science", 20.0);
        Node node3 = new Node("N3", List.of(), 4.0, true, "Math", 50.0);

        List<Node> nodes = Arrays.asList(node1, node2, node3);

        // Simulate some prior data
        student.updateAvgTimeSpent("N1", 30);
        student.updateAvgTimeSpent("N2", 20);
        student.updateAvgTimeSpent("N3", 50);

        // Fail attempts
        student.incrementFailAttempts("N3");

        // Partial completion on N3
        student.updatePartialCompletion("N3", 10);

        // Last review dates
        node1.setLastReviewDate(LocalDate.now().minusDays(10));
        node2.setLastReviewDate(LocalDate.now().minusDays(3));
        node3.setLastReviewDate(LocalDate.now().minusDays(20));

        node2.setDaysUntilTest(5);

        node1.setInstructorTagged(true);

        SchedulerEngine scheduler = new SchedulerEngine(true);
        List<Task> tasks = scheduler.generateTasks(nodes, student);

        System.out.println("Scheduled tasks:");
        for (Task t : tasks) {
            System.out.printf("Node: %s, Duration: %.2f, Fragment: %b%n", t.getNodeId(), t.getEstimatedDuration(), t.isFragment());
        }
    }
}
