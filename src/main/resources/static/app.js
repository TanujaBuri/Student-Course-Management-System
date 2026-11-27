const STORAGE_KEY = "scms_session";
let currentStudent = null;
let myEnrollments = [];
let editingCourseId = null;

function getSession() {
    const raw = localStorage.getItem(STORAGE_KEY);
    return raw ? JSON.parse(raw) : null;
}

function saveSession(authData) {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(authData));
}

function clearSession() {
    localStorage.removeItem(STORAGE_KEY);
    currentStudent = null;
    myEnrollments = [];
    editingCourseId = null;
}

function showAlert(message, type = "success") {
    const box = document.getElementById("alertBox");
    box.textContent = message;
    box.className = "alert " + type;
}

function clearAlert() {
    document.getElementById("alertBox").className = "alert hidden";
}

function addCell(row, text) {
    const td = document.createElement("td");
    td.textContent = text;
    row.appendChild(td);
    return td;
}

function createStatusBadge(status) {
    const span = document.createElement("span");
    span.textContent = status;
    span.className = "badge " +
        (status === "ACTIVE" ? "badge-active" : "badge-dropped");
    return span;
}

async function apiFetch(url, options = {}) {
    const session = getSession();
    const headers = { "Content-Type": "application/json", ...options.headers };

    if (session && session.token) {
        headers["Authorization"] = "Bearer " + session.token;
    }

    const response = await fetch(url, { ...options, headers });
    const text = await response.text();
    let data = null;
    if (text) {
        try { data = JSON.parse(text); } catch { data = null; }
    }

    if (!response.ok) {
        if (response.status === 401 && session) {
            clearSession();
            renderApp();
        }
        const msg = (data && data.message)
            ? data.message
            : "Request failed (" + response.status + ")";
        const err = new Error(msg);
        err.status = response.status;
        throw err;
    }

    return data;
}

async function renderApp() {
    const session = getSession();
    const authSection = document.getElementById("authSection");
    const dashboardSection = document.getElementById("dashboardSection");
    const userBar = document.getElementById("userBar");

    if (!session) {
        authSection.classList.remove("hidden");
        dashboardSection.classList.add("hidden");
        userBar.classList.add("hidden");
        return;
    }

    authSection.classList.add("hidden");
    dashboardSection.classList.remove("hidden");
    userBar.classList.remove("hidden");

    document.getElementById("userBadge").textContent =
        session.email + " (" + session.role + ")";
    document.getElementById("welcomeHeading").textContent =
        "Welcome, " + session.email + "!";
    document.getElementById("welcomeSubtext").textContent =
        "Role: " + session.role + " | User ID: " + session.id;

    const isStudent = session.role === "STUDENT";
    const isAdmin = session.role === "ADMIN";

    document.getElementById("studentProfileCard").classList.toggle("hidden", !isStudent);
    document.getElementById("adminCourseCard").classList.toggle("hidden", !isAdmin);
    document.getElementById("adminStudentsCard").classList.toggle("hidden", !isAdmin);

    if (isStudent) {
        document.getElementById("rosterCard").classList.add("hidden");
        await loadStudentData(session.id);
    } else {
        document.getElementById("enrollmentsCard").classList.add("hidden");
        currentStudent = null;
        myEnrollments = [];
    }

    if (isAdmin) {
        await loadAllStudents();
    }

    await loadCourses();
}

async function loadStudentData(userId) {
    try {
        currentStudent = await apiFetch("/api/students/user/" + userId);
        document.getElementById("profileTitle").textContent =
            "My Student Profile (ID: " + currentStudent.id + ")";
        document.getElementById("profName").value = currentStudent.fullName;
        document.getElementById("profDept").value = currentStudent.department;
        document.getElementById("profYear").value = currentStudent.year;
        document.getElementById("profileSubmitBtn").textContent = "Update Profile";

        document.getElementById("enrollmentsCard").classList.remove("hidden");
        myEnrollments = await apiFetch(
            "/api/enrollments/student/" + currentStudent.id);
        renderEnrollments();
    } catch (err) {
        if (err.status === 404) {
            currentStudent = null;
            myEnrollments = [];
            document.getElementById("profileTitle").textContent =
                "Create Your Student Profile";
            document.getElementById("profileForm").reset();
            document.getElementById("profileSubmitBtn").textContent =
                "Create Profile";
            document.getElementById("enrollmentsCard").classList.add("hidden");
        } else {
            showAlert(err.message, "error");
        }
    }
}

function renderEnrollments() {
    const tbody = document.getElementById("enrollmentsBody");
    tbody.innerHTML = "";

    if (myEnrollments.length === 0) {
        const tr = document.createElement("tr");
        const td = addCell(tr, "You are not enrolled in any courses yet.");
        td.colSpan = 5;
        td.className = "muted";
        tbody.appendChild(tr);
        return;
    }

    for (const item of myEnrollments) {
        const tr = document.createElement("tr");
        addCell(tr, item.courseCode);
        addCell(tr, item.courseName);
        addCell(tr, item.enrollmentDate);

        const statusTd = document.createElement("td");
        statusTd.appendChild(createStatusBadge(item.status));
        tr.appendChild(statusTd);

        const actionTd = document.createElement("td");
        if (item.status === "ACTIVE") {
            const btn = document.createElement("button");
            btn.textContent = "Drop";
            btn.className = "btn btn-sm btn-danger";
            btn.onclick = () => dropCourse(item.id);
            actionTd.appendChild(btn);
        } else {
            const span = document.createElement("span");
            span.textContent = "Dropped";
            span.className = "muted";
            actionTd.appendChild(span);
        }
        tr.appendChild(actionTd);
        tbody.appendChild(tr);
    }
}

async function loadCourses() {
    const courses = await apiFetch("/api/courses");
    const tbody = document.getElementById("coursesBody");
    const session = getSession();
    const isStudent = session && session.role === "STUDENT";
    const isAdmin = session && session.role === "ADMIN";

    tbody.innerHTML = "";

    for (const course of courses) {
        const tr = document.createElement("tr");
        addCell(tr, course.courseCode);
        addCell(tr, course.courseName);
        addCell(tr, String(course.credits));
        addCell(tr, String(course.capacity));

        const actionTd = document.createElement("td");
        if (isStudent) {
            if (!currentStudent) {
                const span = document.createElement("span");
                span.textContent = "Create profile first";
                span.className = "muted";
                actionTd.appendChild(span);
            } else {
                const existing = myEnrollments.find(
                    e => e.courseId === course.id);
                const btn = document.createElement("button");
                btn.className = "btn btn-sm";

                if (existing && existing.status === "ACTIVE") {
                    btn.textContent = "Enrolled";
                    btn.disabled = true;
                } else {
                    btn.textContent = existing ? "Re-enroll" : "Enroll";
                    btn.onclick = () => enrollCourse(course.id);
                }
                actionTd.appendChild(btn);
            }
        } else if (isAdmin) {
            const group = document.createElement("div");
            group.className = "btn-group";

            const editBtn = document.createElement("button");
            editBtn.textContent = "Edit";
            editBtn.className = "btn btn-sm btn-secondary";
            editBtn.onclick = () => startEditCourse(course);

            const rosterBtn = document.createElement("button");
            rosterBtn.textContent = "Roster";
            rosterBtn.className = "btn btn-sm";
            rosterBtn.onclick = () => loadCourseRoster(course);

            group.appendChild(editBtn);
            group.appendChild(rosterBtn);
            actionTd.appendChild(group);
        }
        tr.appendChild(actionTd);
        tbody.appendChild(tr);
    }
}

async function loadAllStudents() {
    try {
        const students = await apiFetch("/api/students");
        const tbody = document.getElementById("adminStudentsBody");
        tbody.innerHTML = "";

        for (const s of students) {
            const tr = document.createElement("tr");
            addCell(tr, String(s.id));
            addCell(tr, s.fullName);
            addCell(tr, s.user ? s.user.email : "");
            addCell(tr, s.department);
            addCell(tr, String(s.year));
            tbody.appendChild(tr);
        }
    } catch (err) {
        showAlert(err.message, "error");
    }
}

async function loadCourseRoster(course) {
    clearAlert();
    try {
        const roster = await apiFetch(
            "/api/enrollments/course/" + course.id);
        document.getElementById("rosterCard").classList.remove("hidden");
        document.getElementById("rosterTitle").textContent =
            "Roster: " + course.courseCode + " — " + course.courseName;

        const tbody = document.getElementById("rosterBody");
        tbody.innerHTML = "";

        if (roster.length === 0) {
            const tr = document.createElement("tr");
            const td = addCell(tr, "No enrollments in this course yet.");
            td.colSpan = 4;
            td.className = "muted";
            tbody.appendChild(tr);
            return;
        }

        for (const item of roster) {
            const tr = document.createElement("tr");
            addCell(tr, String(item.studentId));
            addCell(tr, item.studentName);
            addCell(tr, item.enrollmentDate);
            const statusTd = document.createElement("td");
            statusTd.appendChild(createStatusBadge(item.status));
            tr.appendChild(statusTd);
            tbody.appendChild(tr);
        }
    } catch (err) {
        showAlert(err.message, "error");
    }
}

function startEditCourse(course) {
    editingCourseId = course.id;
    document.getElementById("courseFormTitle").textContent =
        "Edit Course: " + course.courseCode;
    document.getElementById("courseCodeInput").value = course.courseCode;
    document.getElementById("courseNameInput").value = course.courseName;
    document.getElementById("courseCreditsInput").value = course.credits;
    document.getElementById("courseCapacityInput").value = course.capacity;
    document.getElementById("courseSubmitBtn").textContent = "Update Course";
    document.getElementById("cancelEditBtn").classList.remove("hidden");
    window.scrollTo({ top: 0, behavior: "smooth" });
}

function resetCourseForm() {
    editingCourseId = null;
    document.getElementById("courseForm").reset();
    document.getElementById("courseFormTitle").textContent = "Create New Course";
    document.getElementById("courseSubmitBtn").textContent = "Create Course";
    document.getElementById("cancelEditBtn").classList.add("hidden");
}

async function enrollCourse(courseId) {
    clearAlert();
    try {
        await apiFetch("/api/enrollments", {
            method: "POST",
            body: JSON.stringify({
                studentId: currentStudent.id,
                courseId: courseId
            })
        });
        showAlert("Enrolled successfully!");
        await renderApp();
    } catch (err) {
        showAlert(err.message, "error");
    }
}

async function dropCourse(enrollmentId) {
    clearAlert();
    try {
        await apiFetch("/api/enrollments/" + enrollmentId + "/drop", {
            method: "PATCH"
        });
        showAlert("Course dropped.");
        await renderApp();
    } catch (err) {
        showAlert(err.message, "error");
    }
}

document.getElementById("courseForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    clearAlert();
    const payload = {
        courseCode: document.getElementById("courseCodeInput").value.trim(),
        courseName: document.getElementById("courseNameInput").value.trim(),
        credits: Number(document.getElementById("courseCreditsInput").value),
        capacity: Number(document.getElementById("courseCapacityInput").value)
    };

    try {
        if (editingCourseId) {
            await apiFetch("/api/courses/" + editingCourseId, {
                method: "PUT",
                body: JSON.stringify(payload)
            });
            showAlert("Course updated!");
        } else {
            await apiFetch("/api/courses", {
                method: "POST",
                body: JSON.stringify(payload)
            });
            showAlert("Course created!");
        }
        resetCourseForm();
        await loadCourses();
    } catch (err) {
        showAlert(err.message, "error");
    }
});

document.getElementById("cancelEditBtn").addEventListener("click", resetCourseForm);

document.getElementById("profileForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    clearAlert();
    const session = getSession();
    const fullName = document.getElementById("profName").value.trim();
    const department = document.getElementById("profDept").value.trim();
    const year = Number(document.getElementById("profYear").value);

    try {
        if (currentStudent) {
            await apiFetch("/api/students/" + currentStudent.id, {
                method: "PUT",
                body: JSON.stringify({ fullName, department, year })
            });
            showAlert("Profile updated!");
        } else {
            await apiFetch("/api/students", {
                method: "POST",
                body: JSON.stringify({
                    userId: session.id, fullName, department, year
                })
            });
            showAlert("Student profile created!");
        }
        await renderApp();
    } catch (err) {
        showAlert(err.message, "error");
    }
});

document.getElementById("loginForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    clearAlert();
    const email = document.getElementById("loginEmail").value.trim();
    const password = document.getElementById("loginPassword").value;

    try {
        const authData = await apiFetch("/api/auth/login", {
            method: "POST",
            body: JSON.stringify({ email, password })
        });
        saveSession(authData);
        e.target.reset();
        showAlert("Signed in successfully!");
        await renderApp();
    } catch (err) {
        showAlert(err.message, "error");
    }
});

document.getElementById("registerForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    clearAlert();
    const email = document.getElementById("regEmail").value.trim();
    const password = document.getElementById("regPassword").value;

    try {
        await apiFetch("/api/users", {
            method: "POST",
            body: JSON.stringify({ email, password })
        });
        e.target.reset();
        showAlert("Account created! You can now sign in.");
    } catch (err) {
        showAlert(err.message, "error");
    }
});

document.getElementById("logoutBtn").addEventListener("click", () => {
    clearSession();
    resetCourseForm();
    document.getElementById("rosterCard").classList.add("hidden");
    showAlert("Logged out.");
    renderApp();
});

renderApp();