// Circular Progress Bar
const circle = document.querySelector('.progress-ring__circle');
const radius = circle.r.baseVal.value;
const circumference = 2 * Math.PI * radius;
const progressText = document.querySelector('.progress-text');

function setProgress(progress) {
  const offset = circumference - (progress / 100) * circumference;
  circle.style.strokeDashoffset = offset;
  progressText.textContent = `${progress}%`;
}

// Generate random progress value
const randomProgress = Math.floor(Math.random() * 101);
setProgress(randomProgress);

// Daily Activity Graph
const ctx = document.getElementById('activityChart').getContext('2d');

function generateRandomData() {
  return Array.from({ length: 7 }, () => Math.floor(Math.random() * 101));
}

const activityChart = new Chart(ctx, {
  type: 'line',
  data: {
    labels: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'],
    datasets: [{
      label: 'Activity Level',
      data: generateRandomData(),
      borderColor: 'rgba(0, 123, 255, 1)',
      backgroundColor: 'rgba(0, 123, 255, 0.2)',
      fill: true,
      tension: 0.4
    }]
  },
  options: {
    responsive: true,
    scales: {
      y: {
        beginAtZero: true,
        max: 110
      }
    }
  }
});

// Course Selection List
const courseList = document.getElementById('courseList');

courseList.addEventListener('click', (event) => {
  const selectedCourse = event.target.closest('li');
  if (selectedCourse) {
    alert(`You have selected: ${selectedCourse.textContent.trim()}`);
  }
});
