import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class AdaptiveScheduler {

    // ------------------ Student -------------------
    public static class Student {
        private String id;
        private Map<String, Double> avgTimeSpent;          // average time spent per nodeId
        private Map<String, Integer> failAttempts;         // failed attempts per nodeId
        private Map<String, Double> partialCompletion;     // partial completed time per nodeId
        private Map<String, LocalDate> lastFragmentDates;  // last fragmentation time per nodeId
        private double learningSpeedFactor = 1.0;          // factor (1.0 = baseline)
        private double dailyAvailableTime;                 // minutes available to study per day

        public Student(String id, double dailyAvailableTime) {
            this.id = id;
            this.dailyAvailableTime = dailyAvailableTime;
            this.avgTimeSpent = new HashMap<>();
            this.failAttempts = new HashMap<>();
            this.partialCompletion = new HashMap<>();
            this.lastFragmentDates = new HashMap<>();
        }

        public String getId() {
            return id;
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

        /**
         * Update the running average time spent on a node.
         */
        public void updateAvgTimeSpent(String nodeId, double newTime) {
            double alpha = 0.3;  // smoothing factor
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
            double prev = partialCompletion.getOrDefault(nodeId, 0.0);
            partialCompletion.put(nodeId, prev + timeSpent);
        }

        public void resetPartialCompletion(String nodeId) {
            partialCompletion.remove(nodeId);
        }

        public boolean hasPartialFragment(String nodeId) {
            return partialCompletion.containsKey(nodeId) && partialCompletion.get(nodeId) > 0.0;
        }

        /**
         * Remaining time = estimatedTime minus what was already completed in fragments.
         */
        public double getRemainingTime(String nodeId, double estimatedTime) {
            double done = partialCompletion.getOrDefault(nodeId, 0.0);
            double rem = estimatedTime - done;
            return rem < 0 ? 0 : rem;
        }

        public LocalDate getLastFragmentDate(String nodeId) {
            return lastFragmentDates.getOrDefault(nodeId, LocalDate.MIN);
        }

        public void updateLastFragmentDate(String nodeId) {
            lastFragmentDates.put(nodeId, LocalDate.now());
        }

        /**
         * Has this node been fragmented recently (within cooldown days)?
         */
        public boolean recentlyFragmented(String nodeId, int cooldownDays) {
            LocalDate last = getLastFragmentDate(nodeId);
            return last.plusDays(cooldownDays).isAfter(LocalDate.now());
        }

        /**
         * Adjust learning speed factor given ratio = actual / estimated.
         * Clamp the ratio to [0.5, 2.0], then rise/fall by small steps.
         */
        public void adjustLearningSpeed(double actualToEstimatedRatio) {
            // clamp
            double r = Math.max(0.5, Math.min(2.0, actualToEstimatedRatio));
            double adjustmentStep = 0.1;

            if (r > 1.05) {
                learningSpeedFactor = Math.min(2.0, learningSpeedFactor + adjustmentStep);
            } else if (r < 0.95) {
                learningSpeedFactor = Math.max(0.5, learningSpeedFactor - adjustmentStep);
            }
        }

        /**
         * Called when a full (non-fragment) task is completed.
         */
        public void onTaskCompleted(String nodeId, double actualTime, double estimatedTime) {
            updateAvgTimeSpent(nodeId, actualTime);
            adjustLearningSpeed(actualTime / estimatedTime);

            // If partial completion equals or exceeds full estimate, reset it
            if (hasPartialFragment(nodeId)) {
                double done = partialCompletion.getOrDefault(nodeId, 0.0);
                if (done >= estimatedTime) {
                    resetPartialCompletion(nodeId);
                }
            }
        }

        /**
         * Called when a fragment (partial task) is completed.
         */
        public void onFragmentCompleted(String nodeId, double fragmentTime) {
            updatePartialCompletion(nodeId, fragmentTime);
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
        private double estimatedTime;
        private LocalDate lastReviewDate;
        private Integer daysUntilTest;  // nullable
        private boolean fragmentable;
        private String topic;
        private double baseEstimatedTime;  // fallback estimate
        private double finalPriority;

        public Node(String id, List<String> prerequisites,
                    double basePriority, boolean fragmentable,
                    String topic, double baseEstimatedTime) {
            this.id = id;
            this.prerequisites = new ArrayList<>(prerequisites);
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
            this.finalPriority = 0.0;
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
            return (topic != null) ? topic : "General";
        }

        public void setTopic(String topic) {
            this.topic = topic;
        }

        public double getBaseEstimatedTime() {
            return baseEstimatedTime;
        }

        public void setFinalPriority(double priority) {
            this.finalPriority = priority;
        }

        public double getFinalPriority() {
            return finalPriority;
        }

        /**
         * Checks whether all prerequisites are either completed, or partial/failed attempt exists.
         */
        public boolean arePrerequisitesMet(Student student, List<Node> allNodes) {
            for (String pid : prerequisites) {
                Node prereq = findNodeById(pid, allNodes);
                if (prereq != null && !prereq.isCompleted()) {
                    // if prereq hasn't been partially done or failed, then cannot proceed
                    if (!student.hasPartialFragment(pid) && student.getFailedAttempts(pid) == 0) {
                        return false;
                    }
                }
            }
            return true;
        }

        private Node findNodeById(String pid, List<Node> allNodes) {
            for (Node n : allNodes) {
                if (n.getId().equals(pid)) {
                    return n;
                }
            }
            return null;
        }

        public long daysSinceLastReview() {
            return ChronoUnit.DAYS.between(lastReviewDate, LocalDate.now());
        }
    }

    // ------------------ Task -------------------
    public static class Task {
        private final String nodeId;
        private final double estimatedDuration;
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

    // ------------------ PriorityCalculator -------------------
    public static class PriorityCalculator {
        public static final double DIFFICULTY_BOOST = 1.5;
        public static final double INSTRUCTOR_BOOST = 2.0;
        public static final double REVIEW_BOOST = 1.0;
        public static final double TEST_BOOST = 3.0;

        /**
         * Compute dynamic priority of a node for this student.
         */
        public static double calculate(Node node, Student student) {
            double priority = node.getBasePriority();

            // decay based on how long since last review
            long daysSince = node.daysSinceLastReview();
            double decayConst = 0.1;
            priority *= Math.exp(-decayConst * daysSince);

            int fails = student.getFailedAttempts(node.getId());
            double avgTime = student.getAvgTimeSpent(node.getId());
            double difficultyScore = fails + (avgTime / 10.0);

            priority += DIFFICULTY_BOOST * difficultyScore / student.getLearningSpeedFactor();

            if (node.isInstructorTagged()) {
                priority += INSTRUCTOR_BOOST;
            }
            if (node.isReview()) {
                priority += REVIEW_BOOST;
            }

            if (node.getDaysUntilTest().isPresent()) {
                int daysLeft = node.getDaysUntilTest().get();
                double portion = (7.0 - Math.min(daysLeft, 7)) / 7.0;
                double scaled = TEST_BOOST * (1.0 + portion);
                priority += scaled;
            }

            if (student.hasPartialFragment(node.getId())) {
                priority += 3.0;
            }

            return Math.max(0, priority);
        }
    }

    // ------------------ SchedulerEngine -------------------
    public static class SchedulerEngine {
        private static final double PRIORITY_THRESHOLD = 1.0;
        private static final int FRAGMENTATION_COOLDOWN_DAYS = 7;  // days between fragmentations
        private boolean debug;

        public SchedulerEngine(boolean debug) {
            this.debug = debug;
        }

        /**
         * Generate a list of tasks (full or fragments) for today given available time.
         */
        public List<Task> generateTasks(List<Node> allNodes, Student student) {
            List<Task> finalTasks = new ArrayList<>();
            double remainingTime = student.getDailyAvailableTime();

            // 1. Filter eligible nodes (prereqs met, not completed)
            List<Node> eligible = new ArrayList<>();
            for (Node n : allNodes) {
                if (!n.isCompleted() && n.arePrerequisitesMet(student, allNodes)) {
                    eligible.add(n);
                }
            }

            // 2. Prioritize nodes which have partial fragments
            List<Node> partialFirst = new ArrayList<>();
            for (Node n : eligible) {
                if (student.hasPartialFragment(n.getId())) {
                    partialFirst.add(n);
                }
            }
            eligible.removeAll(partialFirst);
            eligible.addAll(0, partialFirst);

            // 3. Compute priorities & set estimated times
            for (Node node : eligible) {
                boolean isReview = isReviewDue(node);
                node.setReview(isReview);

                double prio = PriorityCalculator.calculate(node, student);
                if (prio < PRIORITY_THRESHOLD) {
                    if (debug) {
                        System.out.printf("DEBUG: Skipping %s, priority %.3f < threshold%n",
                                node.getId(), prio);
                    }
                    continue;
                }

                if (isReview) {
                    prio += getReviewWeightForDay(node.daysSinceLastReview()) * 2.0;
                }

                double est = estimateTime(node, student);
                node.setEstimatedTime(est);
                node.setFinalPriority(prio);
            }

            // 4. Sort descending by finalPriority
            eligible.sort(Comparator.comparingDouble(Node::getFinalPriority).reversed());

            // 5. Interleaving by topic
            Map<String, Queue<Node>> topicQueues = new HashMap<>();
            for (Node n : eligible) {
                topicQueues.computeIfAbsent(n.getTopic(), k -> new LinkedList<>()).add(n);
            }

            // 6. Greedily pick tasks from topic queues
            while (remainingTime > 0 && !topicQueues.isEmpty()) {
                Iterator<Map.Entry<String, Queue<Node>>> it = topicQueues.entrySet().iterator();
                boolean madeProgress = false;

                while (it.hasNext() && remainingTime > 0) {
                    Map.Entry<String, Queue<Node>> entry = it.next();
                    Queue<Node> q = entry.getValue();
                    if (q.isEmpty()) {
                        it.remove();
                        continue;
                    }

                    Node node = q.peek();

                    double remNodeTime = student.hasPartialFragment(node.getId())
                            ? student.getRemainingTime(node.getId(), node.getEstimatedTime())
                            : node.getEstimatedTime();

                    // Decide whether to fragment
                    boolean tryFragment = node.isFragmentable()
                            && remNodeTime > remainingTime
                            && remNodeTime > (student.getDailyAvailableTime() * 0.5)
                            && !student.recentlyFragmented(node.getId(), FRAGMENTATION_COOLDOWN_DAYS);

                    if (tryFragment) {
                        // Only fragment if remaining portion is reasonably big
                        if (remNodeTime > 10) {
                            List<Task> frags = fragmentNode(node, remainingTime, student);
                            for (Task frag : frags) {
                                if (frag.getEstimatedDuration() <= remainingTime) {
                                    finalTasks.add(frag);
                                    remainingTime -= frag.getEstimatedDuration();
                                }
                            }
                            student.updateLastFragmentDate(node.getId());
                            q.poll();
                            madeProgress = true;
                            if (debug) {
                                System.out.printf("DEBUG: Fragmented node %s into %d parts%n",
                                        node.getId(), frags.size());
                            }
                        } else {
                            // if it's very small, just take as full
                            finalTasks.add(new Task(node.getId(), remNodeTime, false));
                            remainingTime -= remNodeTime;
                            q.poll();
                            madeProgress = true;
                        }
                    } else {
                        if (remNodeTime <= remainingTime) {
                            finalTasks.add(new Task(node.getId(), remNodeTime, false));
                            remainingTime -= remNodeTime;
                            q.poll();
                            madeProgress = true;
                        } else {
                            // move this node to end of queue
                            q.add(q.poll());
                        }
                    }
                }

                if (!madeProgress) {
                    break;
                }
            }

            if (debug) {
                System.out.println("DEBUG: Final scheduled tasks:");
                for (Task t : finalTasks) {
                    System.out.printf("  Task: %s, Time: %.2f, Fragment: %b%n",
                            t.getNodeId(), t.getEstimatedDuration(), t.isFragment());
                }
            }

            return finalTasks;
        }

        /**
         * Estimate time for a node given student's speed factor and history.
         */
        private double estimateTime(Node node, Student student) {
            double base = node.getBaseEstimatedTime();
            double avg = student.getAvgTimeSpent(node.getId());
            double chosen = (avg > 0) ? avg : base;
            return chosen / student.getLearningSpeedFactor();
        }

        private boolean isReviewDue(Node node) {
            return node.daysSinceLastReview() > 7;
        }

        private double getReviewWeightForDay(long days) {
            return Math.min(3.0, days / 7.0);
        }

        /**
         * Breaks a node’s remaining time into fragments (up to half-size chunks or less).
         */
        private List<Task> fragmentNode(Node node, double availableTime, Student student) {
            List<Task> fragments = new ArrayList<>();
            double total = node.getEstimatedTime();
            double maxFrag = Math.min(availableTime, total * 0.5);
            if (maxFrag <= 0) {
                fragments.add(new Task(node.getId(), total, false));
                return fragments;
            }
            int parts = (int) Math.ceil(total / maxFrag);
            for (int i = 0; i < parts; i++) {
                double fragDur = (i == parts - 1) ? (total - i * maxFrag) : maxFrag;
                fragments.add(new Task(node.getId(), fragDur, true));
            }
            return fragments;
        }

        /**
         * Simulate completing a task (full or fragment).
         * In a real system, this would be triggered by the UI or learner's actions.
         */
        public void simulateTaskCompletion(Student student, Task task) {
            double actualTime = task.getEstimatedDuration() * (0.8 + Math.random() * 0.4);
            if (task.isFragment()) {
                student.onFragmentCompleted(task.getNodeId(), actualTime);
            } else {
                student.onTaskCompleted(task.getNodeId(), actualTime, task.getEstimatedDuration());
            }

            if (debug) {
                System.out.printf("DEBUG: Completed %s task %s, actual time = %.2f, new speed factor = %.2f%n",
                        (task.isFragment() ? "fragment" : "full"),
                        task.getNodeId(),
                        actualTime,
                        student.getLearningSpeedFactor());
            }
        }
    }

    // ------------------ Example Main -------------------
    public static void main(String[] args) {
        Student student = new Student("S1", 90);
        Node n1 = new Node("N1", List.of(), 5.0, true, "Math", 30.0);
        Node n2 = new Node("N2", List.of("N1"), 3.0, false, "Science", 20.0);
        Node n3 = new Node("N3", List.of(), 4.0, true, "Math", 50.0);

        List<Node> nodes = Arrays.asList(n1, n2, n3);

        // pre-populate history
        student.updateAvgTimeSpent("N1", 30);
        student.updateAvgTimeSpent("N2", 20);
        student.updateAvgTimeSpent("N3", 50);
        student.incrementFailAttempts("N3");
        student.updatePartialCompletion("N3", 10);

        n1.setLastReviewDate(LocalDate.now().minusDays(10));
        n2.setLastReviewDate(LocalDate.now().minusDays(3));
        n3.setLastReviewDate(LocalDate.now().minusDays(20));
        n2.setDaysUntilTest(5);
        n1.setInstructorTagged(true);

        SchedulerEngine engine = new SchedulerEngine(true);
        List<Task> tasks = engine.generateTasks(nodes, student);

        System.out.println("=== Scheduled Tasks ===");
        for (Task t : tasks) {
            System.out.printf("Node: %s, Duration: %.2f, Fragment: %b%n",
                    t.getNodeId(), t.getEstimatedDuration(), t.isFragment());
            engine.simulateTaskCompletion(student, t);
        }
    }
}
