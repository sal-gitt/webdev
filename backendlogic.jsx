import React, { useState, useEffect, useRef } from "react";

// Sample data for demonstration

const COURSES = [
  {
    id: "ds",
    name: "Data Structures",
    chapters: [
      {
        id: "arrays",
        name: "Arrays",
        nodes: [
          {
            id: "arr_intro",
            name: "Introduction to Arrays",
            estTime: 30,
            difficulty: 2,
            instructorEmphasis: 1,
            prereqs: [],
            topic: "Arrays",
            fragmentable: false,
            lastReviewDaysAgo: 10,
            failures: 1,
            partialCompleted: false,
            upcomingTest: false,
          },
          {
            id: "arr_adv",
            name: "Advanced Arrays",
            estTime: 60,
            difficulty: 4,
            instructorEmphasis: 2,
            prereqs: ["arr_intro"],
            topic: "Arrays",
            fragmentable: true,
            lastReviewDaysAgo: 30,
            failures: 3,
            partialCompleted: false,
            upcomingTest: true,
          },
        ],
      },
      {
        id: "trees",
        name: "Trees",
        nodes: [
          {
            id: "trees_intro",
            name: "Introduction to Trees",
            estTime: 45,
            difficulty: 3,
            instructorEmphasis: 1,
            prereqs: [],
            topic: "Trees",
            fragmentable: false,
            lastReviewDaysAgo: 5,
            failures: 0,
            partialCompleted: true,
            upcomingTest: false,
          },
          {
            id: "trees_traversal",
            name: "Tree Traversal",
            estTime: 50,
            difficulty: 4,
            instructorEmphasis: 3,
            prereqs: ["trees_intro"],
            topic: "Trees",
            fragmentable: true,
            lastReviewDaysAgo: 15,
            failures: 2,
            partialCompleted: false,
            upcomingTest: false,
          },
        ],
      },
    ],
  },
  {
    id: "algo",
    name: "Algorithms",
    chapters: [
      {
        id: "sorting",
        name: "Sorting Algorithms",
        nodes: [
          {
            id: "sort_intro",
            name: "Sorting Introduction",
            estTime: 40,
            difficulty: 2,
            instructorEmphasis: 1,
            prereqs: [],
            topic: "Sorting",
            fragmentable: false,
            lastReviewDaysAgo: 7,
            failures: 1,
            partialCompleted: false,
            upcomingTest: false,
          },
          {
            id: "quick_sort",
            name: "Quick Sort",
            estTime: 60,
            difficulty: 5,
            instructorEmphasis: 3,
            prereqs: ["sort_intro"],
            topic: "Sorting",
            fragmentable: true,
            lastReviewDaysAgo: 20,
            failures: 4,
            partialCompleted: false,
            upcomingTest: true,
          },
        ],
      },
    ],
  },
];

// Utility: exponential decay for priority weighting
function expDecay(days, halfLife = 14) {
  return Math.pow(0.5, days / halfLife);
}

// Priority calculator based on described factors
function calculatePriority(node) {
  // Base priority: difficulty + instructor emphasis + upcoming test bonus + partial completed boost
  const basePriority = node.difficulty + node.instructorEmphasis * 1.5;
  const testBonus = node.upcomingTest ? 3 : 0;
  const partialBonus = node.partialCompleted ? 2 : 0;
  const decayFactor = expDecay(node.lastReviewDaysAgo);

  // Failures increase priority
  const failureFactor = 1 + node.failures * 0.3;

  const priority =
    (basePriority + testBonus + partialBonus) * decayFactor * failureFactor;
  return priority;
}

// Flatten all nodes from course for filtering/scheduling
function getAllNodes(course) {
  let nodes = [];
  for (const chapter of course.chapters) {
    for (const node of chapter.nodes) {
      nodes.push(node);
    }
  }
  return nodes;
}

// Check if prerequisites are met (simplified: prereqs completed = no prereqs or marked as partialCompleted or complete)
function prereqsMet(node, completedNodeIds) {
  if (!node.prereqs.length) return true;
  return node.prereqs.every((pr) => completedNodeIds.has(pr));
}

function SchedulerApp() {
  // States
  const [selectedCourseId, setSelectedCourseId] = useState(null);
  const [selectedCourse, setSelectedCourse] = useState(null);
  const [nodes, setNodes] = useState([]);
  const [prioritizedNodes, setPrioritizedNodes] = useState([]);
  const [availableTime, setAvailableTime] = useState(120); // default 2 hours
  const [scheduledTasks, setScheduledTasks] = useState([]);
  const [completedNodes, setCompletedNodes] = useState(new Set());
  const [showPriorityCalc, setShowPriorityCalc] = useState(false);
  const [interleavedNodes, setInterleavedNodes] = useState([]);
  const [simulating, setSimulating] = useState(false);
  const [metrics, setMetrics] = useState({
    avgTimePerNode: 40,
    failedAttempts: 2,
    partialCompletions: 1,
    fragmentationHistory: 0,
    learningSpeedFactor: 1,
  });
  const [day, setDay] = useState(1);
  const [feedbacks, setFeedbacks] = useState({}); // nodeId => feedback type

  // Handle course selection
  useEffect(() => {
    if (selectedCourseId) {
      const course = COURSES.find((c) => c.id === selectedCourseId);
      setSelectedCourse(course);
      // Extract nodes
      let allNodes = getAllNodes(course);
      setNodes(allNodes);
      setPrioritizedNodes([]);
      setScheduledTasks([]);
      setCompletedNodes(new Set());
      setInterleavedNodes([]);
      setShowPriorityCalc(false);
      setDay(1);
      setFeedbacks({});
    }
  }, [selectedCourseId]);

  // 1. Filter eligible nodes (prereqs met and not completed)
  function getEligibleNodes() {
    const eligible = nodes.filter(
      (node) => prereqsMet(node, completedNodes) && !completedNodes.has(node.id)
    );
    return eligible;
  }

  // 2. Prioritize partial fragments first
  function sortPartialFirst(nodesArr) {
    return [...nodesArr].sort((a, b) => {
      if (a.partialCompleted && !b.partialCompleted) return -1;
      if (!a.partialCompleted && b.partialCompleted) return 1;
      return 0;
    });
  }

  // 3. Compute priorities
  function computePriorities(nodesArr) {
    return nodesArr.map((node) => ({
      ...node,
      priority: calculatePriority(node),
    }));
  }

  // 4. Sort by priority descending
  function sortByPriority(nodesArr) {
    return [...nodesArr].sort((a, b) => b.priority - a.priority);
  }

  // 5. Group by topic & interleave for variety
  function interleaveByTopic(nodesArr) {
    let groups = {};
    nodesArr.forEach((n) => {
      if (!groups[n.topic]) groups[n.topic] = [];
      groups[n.topic].push(n);
    });
    let topics = Object.keys(groups);
    let result = [];
    let maxLength = Math.max(...topics.map((t) => groups[t].length));

    for (let i = 0; i < maxLength; i++) {
      for (let t of topics) {
        if (groups[t][i]) {
          result.push(groups[t][i]);
        }
      }
    }
    return result;
  }

  // 6. Greedy scheduling with fragmentation
  function scheduleTasks(nodesArr, timeAvailable) {
    let timeLeft = timeAvailable;
    let schedule = [];

    for (let node of nodesArr) {
      if (node.estTime <= timeLeft) {
        schedule.push({ ...node, fragment: false, duration: node.estTime });
        timeLeft -= node.estTime;
      } else if (node.fragmentable && timeLeft >= 10) {
        // Fragment if cooldown allows (simplified cooldown ignored)
        schedule.push({ ...node, fragment: true, duration: timeLeft });
        timeLeft = 0;
        break;
      }
    }

    return schedule;
  }

  // Main pipeline on clicking "Generate Schedule"
  function generateSchedule() {
    setShowPriorityCalc(false);
    let eligible = getEligibleNodes();
    let partialFirst = sortPartialFirst(eligible);
    let withPriority = computePriorities(partialFirst);
    let sorted = sortByPriority(withPriority);
    setPrioritizedNodes(sorted);
    setShowPriorityCalc(true);

    let interleaved = interleaveByTopic(sorted);
    setInterleavedNodes(interleaved);

    let schedule = scheduleTasks(interleaved, availableTime);
    setScheduledTasks(schedule);
  }

  // Simulate task completion (simple random time around estimate + update metrics)
  function simulateCompletion() {
    setSimulating(true);

    let updatedCompleted = new Set(completedNodes);
    let newMetrics = { ...metrics };

    // For demo: update avgTimePerNode with weighted average & learning speed factor slightly changes
    for (let task of scheduledTasks) {
      updatedCompleted.add(task.id);

      // Random actual time: +/- 20%
      let actualTime =
        task.duration * (0.8 + Math.random() * 0.4);

      // Update avgTimePerNode weighted
      newMetrics.avgTimePerNode =
        (newMetrics.avgTimePerNode * 10 + actualTime) / 11;

      // Failures reduce if partial completed tasks completed
      if (task.partialCompleted) {
        newMetrics.failedAttempts = Math.max(0, newMetrics.failedAttempts - 1);
      }

      // Adjust learning speed factor a bit towards 1 as progress improves
      newMetrics.learningSpeedFactor +=
        (1 - newMetrics.learningSpeedFactor) * 0.1;
    }

    setTimeout(() => {
      setCompletedNodes(updatedCompleted);
      setMetrics(newMetrics);
      setSimulating(false);
      setDay(day + 1);
      setScheduledTasks([]);
      setPrioritizedNodes([]);
      setInterleavedNodes([]);
      setShowPriorityCalc(false);
      setFeedbacks({});
    }, 3000);
  }

  // Add feedbacks for completed tasks (random for demo)
  useEffect(() => {
    if (completedNodes.size > 0) {
      let fb = {};
      completedNodes.forEach((id) => {
        // Random feedback type
        const types = ["instructor", "peer", "self"];
        fb[id] = types[Math.floor(Math.random() * types.length)];
      });
      setFeedbacks(fb);
    }
  }, [completedNodes]);

  return (
    <div style={{ padding: 20, fontFamily: "Segoe UI, Tahoma, Geneva, Verdana, sans-serif" }}>
      <h1>Adaptive Scheduler - Student 101</h1>

      {/* Scene 1: Course selection */}
      <section style={{ marginBottom: 30 }}>
        <h2>1. Select a Course</h2>
        {!selectedCourseId && (
          <div>
            {COURSES.map((course) => (
              <button
                key={course.id}
                onClick={() => setSelectedCourseId(course.id)}
                style={{ margin: 5, padding: "8px 15px", fontSize: 16 }}
              >
                {course.name}
              </button>
            ))}
          </div>
        )}

        {selectedCourse && (
          <div style={{ marginTop: 20 }}>
            <strong>Selected Course:</strong> {selectedCourse.name}

            {/* Scene 2: Show nodes by chapter */}
            <div
              style={{
                marginTop: 20,
                border: "1px solid #ccc",
                borderRadius: 5,
                padding: 15,
                maxHeight: 300,
                overflowY: "auto",
                background: "#fafafa",
              }}
            >
              <h3>2. Course Topics Breakdown</h3>
              {selectedCourse.chapters.map((chapter) => (
                <div key={chapter.id} style={{ marginBottom: 15 }}>
                  <h4>{chapter.name}</h4>
                  <div
                    style={{
                      display: "flex",
                      gap: 10,
                      flexWrap: "wrap",
                    }}
                  >
                    {chapter.nodes.map((node) => {
                      const priority = calculatePriority(node);
                      // Color code by difficulty (easy=green, hard=red)
                      const difficultyColor = `rgba(${Math.min(
                        255,
                        node.difficulty * 50
                      )}, ${255 - node.difficulty * 40}, 50, 0.8)`;
                      return (
                        <div
                          key={node.id}
                          style={{
                            padding: 10,
                            borderRadius: 8,
                            backgroundColor: difficultyColor,
                            width: 160,
                            boxShadow:
                              node.partialCompleted
                                ? "0 0 8px 2px #ffa500"
                                : "none",
                            cursor: "default",
                            position: "relative",
                          }}
                          title={`Estimated Time: ${node.estTime}min\nDifficulty: ${node.difficulty}\nInstructor Emphasis: ${node.instructorEmphasis}\nPrereqs: ${
                            node.prereqs.length
                              ? node.prereqs.join(", ")
                              : "None"
                          }`}
                        >
                          <strong>{node.name}</strong>
                          <div style={{ fontSize: 12, marginTop: 5 }}>
                            <div>Time: {node.estTime}min</div>
                            <div>Difficulty: {node.difficulty}</div>
                            <div>
                              Instructor Emphasis: {node.instructorEmphasis}
                            </div>
                            {node.partialCompleted && (
                              <div
                                style={{
                                  color: "#ff7700",
                                  fontWeight: "bold",
                                }}
                              >
                                Partial Completed
                              </div>
                            )}
                            {node.upcomingTest && (
                              <div
                                style={{
                                  color: "#d00",
                                  fontWeight: "bold",
                                }}
                              >
                                Upcoming Test
                              </div>
                            )}
                          </div>
                        </div>
                      );
                    })}
                  </div>
                </div>
              ))}
            </div>

            {/* Scene 5: Input available time */}
            <div style={{ marginTop: 20 }}>
              <h3>5. Enter Available Study Time (minutes)</h3>
              <input
                type="number"
                min={10}
                max={300}
                value={availableTime}
                onChange={(e) => setAvailableTime(Number(e.target.value))}
                style={{ padding: 8, fontSize: 16, width: 100 }}
              />
              <button
                style={{ marginLeft: 15, padding: "8px 15px", fontSize: 16 }}
                onClick={generateSchedule}
                disabled={simulating}
              >
                Generate Schedule
              </button>
            </div>

            {/* Scene 3: Priority Calculation */}
            {showPriorityCalc && (
              <section
                style={{
                  marginTop: 30,
                  border: "1px solid #6a9",
                  borderRadius: 6,
                  padding: 15,
                  background: "#e6ffe6",
                  transition: "all 0.5s ease",
                }}
              >
                <h3>3. Priority Calculation</h3>
                <p>
                  Nodes are assigned priority based on difficulty, instructor
                  emphasis, time since last review, failures, upcoming tests,
                  and partial completions.
                </p>

                <div
                  style={{
                    display: "flex",
                    gap: 10,
                    flexWrap: "wrap",
                    marginTop: 10,
                  }}
                >
                  {prioritizedNodes.map((node) => {
                    const size = 40 + node.priority * 10;
                    return (
                      <div
                        key={node.id}
                        title={`Priority Score: ${node.priority.toFixed(2)}`}
                        style={{
                          background: "#78c0ff",
                          borderRadius: "50%",
                          width: size,
                          height: size,
                          display: "flex",
                          justifyContent: "center",
                          alignItems: "center",
                          color: "#fff",
                          fontWeight: "bold",
                          transition: "all 0.7s ease",
                          flexShrink: 0,
                          fontSize: size / 3,
                          cursor: "default",
                          boxShadow:
                            node.partialCompleted
                              ? "0 0 10px 3px #ffa500"
                              : "none",
                        }}
                      >
                        {node.name.split(" ")[0]}
                      </div>
                    );
                  })}
                </div>
              </section>
            )}

            {/* Scene 4: Interleaving */}
            {interleavedNodes.length > 0 && (
              <section
                style={{
                  marginTop: 30,
                  border: "1px solid #fa3",
                  borderRadius: 6,
                  padding: 15,
                  background: "#fff4e6",
                }}
              >
                <h3>4. Applying Interleaving</h3>
                <p>
                  Nodes are grouped and shuffled by topic to ensure variety and
                  improve retention.
                </p>
                <div
                  style={{
                    display: "flex",
                    gap: 10,
                    flexWrap: "wrap",
                    marginTop: 10,
                  }}
                >
                  {interleavedNodes.map((node, idx) => (
                    <div
                      key={`${node.id}-interleave`}
                      style={{
                        padding: 8,
                        background: "#ffcb66",
                        borderRadius: 6,
                        fontSize: 14,
                        cursor: "default",
                      }}
                      title={`Topic: ${node.topic}`}
                    >
                      {node.name}
                    </div>
                  ))}
                </div>
              </section>
            )}

            {/* Scene 5 continued: Scheduled tasks display */}
            {scheduledTasks.length > 0 && (
              <section
                style={{
                  marginTop: 30,
                  border: "1px solid #369",
                  borderRadius: 6,
                  padding: 15,
                  background: "#e0eaff",
                }}
              >
                <h3>5. Scheduled Tasks</h3>
                <p>
                  Tasks are assigned within your available time, with fragmentation
                  applied if necessary.
                </p>
                <div
                  style={{
                    display: "flex",
                    flexDirection: "column",
                    gap: 10,
                  }}
                >
                  {scheduledTasks.map((task, idx) => (
                    <div
                      key={`${task.id}-task`}
                      style={{
                        background: task.fragment ? "#aaf" : "#5588ff",
                        color: "#fff",
                        padding: "8px 15px",
                        borderRadius: 6,
                        display: "flex",
                        justifyContent: "space-between",
                        alignItems: "center",
                        boxShadow: task.fragment
                          ? "0 0 10px 3px #4488ff"
                          : "none",
                        position: "relative",
                      }}
                    >
                      <div>
                        {task.name}{" "}
                        {task.fragment ? (
                          <em style={{ fontSize: 12 }}>
                            (Fragment: {task.duration.toFixed(0)} min)
                          </em>
                        ) : (
                          <em style={{ fontSize: 12 }}>
                            ({task.estTime} min)
                          </em>
                        )}
                      </div>
                      {feedbacks[task.id] && (
                        <div
                          title={`Feedback: ${feedbacks[task.id]}`}
                          style={{
                            backgroundColor:
                              feedbacks[task.id] === "instructor"
                                ? "#d22"
                                : feedbacks[task.id] === "peer"
                                ? "#2a2"
                                : "#aa2",
                            borderRadius: "50%",
                            width: 16,
                            height: 16,
                          }}
                        ></div>
                      )}
                    </div>
                  ))}
                </div>

                {/* Button to simulate completion */}
                <button
                  style={{
                    marginTop: 20,
                    padding: "10px 20px",
                    fontSize: 16,
                  }}
                  onClick={simulateCompletion}
                  disabled={simulating}
                >
                  {simulating ? "Simulating..." : "Simulate Task Completion"}
                </button>
              </section>
            )}

            {/* Scene 6: Show updated metrics after simulation */}
            {!simulating && day > 1 && (
              <section
                style={{
                  marginTop: 30,
                  border: "1px solid #29a",
                  borderRadius: 6,
                  padding: 15,
                  background: "#ddf",
                }}
              >
                <h3>6. Metrics after Day {day - 1} Completion</h3>
                <ul>
                  <li>
                    Average Time per Node: {metrics.avgTimePerNode.toFixed(1)}{" "}
                    minutes
                  </li>
                  <li>Failed Attempts: {metrics.failedAttempts}</li>
                  <li>Partial Completions: {metrics.partialCompletions}</li>
                  <li>Fragmentation History: {metrics.fragmentationHistory}</li>
                  <li>
                    Learning Speed Factor: {metrics.learningSpeedFactor.toFixed(2)}
                  </li>
                </ul>
              </section>
            )}

            {/* Scene 8 & 9 simplified fast forward */}
            {!simulating && day > 1 && (
              <section
                style={{
                  marginTop: 30,
                  border: "1px solid #383",
                  borderRadius: 6,
                  padding: 15,
                  background: "#efe",
                }}
              >
                <h3>8 & 9. Fast-Forward Simulation & Adaptive Adjustment</h3>
                <p>
                  Over {day - 1} day(s), your study plan has adapted to your
                  performance, balancing priority, diversity, and your personal
                  metrics.
                </p>
                <p>
                  The dashboard now reflects improved metrics and optimized
                  scheduling.
                </p>
                <button
                  onClick={() => setSelectedCourseId(null)}
                  style={{
                    marginTop: 10,
                    padding: "8px 15px",
                    fontSize: 16,
                  }}
                >
                  Start Over / Select Another Course
                </button>
              </section>
            )}
          </div>
        )}
      </section>
    </div>
  );
}

export default SchedulerApp;
