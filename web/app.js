const demoState = {
  role: "ADMIN",
  selectedSlot: "10:00 am",
  doctors: [
    { id: 1, name: "Dr. Ananya Deshmukh", spec: "Cardiology", room: "OPD-101", fee: 750 },
    { id: 2, name: "Dr. Rohan Hegde", spec: "General Medicine", room: "OPD-102", fee: 500 },
    { id: 3, name: "Dr. Meera Bhat", spec: "Dermatology", room: "OPD-104", fee: 600 },
    { id: 4, name: "Dr. Karthik Gowda", spec: "Orthopedics", room: "OPD-201", fee: 700 },
    { id: 5, name: "Dr. Priya Iyer", spec: "Pediatrics", room: "OPD-203", fee: 550 }
  ],
  appointments: [
    { code: "APT-2026-0001", patient: "Arjun Rao", doctor: "Dr. Rohan Hegde", spec: "General Medicine", date: "2026-12-27", time: "10:00 am", reason: "Seasonal Fever & Cough", status: "COMPLETED" },
    { code: "APT-2026-0002", patient: "Sneha Nair", doctor: "Dr. Ananya Deshmukh", spec: "Cardiology", date: "2026-12-29", time: "11:00 am", reason: "Routine Cardiac Checkup", status: "COMPLETED" },
    { code: "APT-2026-0004", patient: "Arjun Rao", doctor: "Dr. Ananya Deshmukh", spec: "Cardiology", date: "2026-12-31", time: "03:00 pm", reason: "Blood Pressure Follow-up", status: "CONFIRMED" },
    { code: "APT-2026-0005", patient: "Divya Kulkarni", doctor: "Dr. Meera Bhat", spec: "Dermatology", date: "2026-12-31", time: "03:30 pm", reason: "Skin Allergy Rash", status: "CONFIRMED" },
    { code: "APT-2026-0006", patient: "Rahul Shetty", doctor: "Dr. Rohan Hegde", spec: "General Medicine", date: "2026-12-31", time: "04:00 pm", reason: "Annual Health Screening", status: "PENDING" }
  ],
  bills: [
    { invoice: "INV-2026-0001", booking: "APT-2026-0001", patient: "Arjun Rao", total: 840.0, paid: 840.0, status: "PAID" },
    { invoice: "INV-2026-0002", booking: "APT-2026-0002", patient: "Sneha Nair", total: 1155.0, paid: 1155.0, status: "PAID" },
    { invoice: "INV-2026-0003", booking: "APT-2026-0003", patient: "Vikram Gowda", total: 1260.0, paid: 600.0, status: "PARTIAL" },
    { invoice: "INV-2026-0004", booking: "APT-2026-0004", patient: "Arjun Rao", total: 787.5, paid: 0.0, status: "UNPAID" }
  ]
};

const slotsList = ["09:30 am", "10:00 am", "10:30 am", "11:30 am", "02:00 pm", "02:30 pm", "04:00 pm"];

function badgeClass(status) {
  if (["CONFIRMED", "COMPLETED", "PAID"].includes(status)) return "badge-teal";
  if (["PENDING", "PARTIAL"].includes(status)) return "badge-amber";
  return "badge-red";
}

function showTab(tabId, btn) {
  document.querySelectorAll(".section").forEach(s => s.classList.remove("active"));
  document.querySelectorAll(".nav-btn").forEach(b => b.classList.remove("active"));
  document.getElementById(tabId).classList.add("active");
  if (btn) btn.classList.add("active");
}

function setRole(role) {
  demoState.role = role;
  document.getElementById("activeRoleText").textContent = role;
  renderAll();
}

function renderSlots() {
  const container = document.getElementById("slotContainer");
  container.innerHTML = "";
  slotsList.forEach(slot => {
    const b = document.createElement("button");
    b.type = "button";
    b.className = "slot-btn" + (demoState.selectedSlot === slot ? " selected" : "");
    b.textContent = slot;
    b.onclick = () => {
      demoState.selectedSlot = slot;
      renderSlots();
    };
    container.appendChild(b);
  });
}

function bookDemoAppointment(e) {
  e.preventDefault();
  const pat = document.getElementById("bookPatient").value.trim() || "Arjun Rao";
  const docId = Number(document.getElementById("bookDoctor").value);
  const date = document.getElementById("bookDate").value;
  const reason = document.getElementById("bookReason").value.trim();
  const toast = document.getElementById("bookToast");

  if (!reason) {
    toast.style.color = "#b91c1c";
    toast.textContent = "Please enter a visit reason.";
    return;
  }

  const doc = demoState.doctors.find(d => d.id === docId) || demoState.doctors[0];
  const conflict = demoState.appointments.some(
    a => a.doctor === doc.name && a.date === date && a.time === demoState.selectedSlot && a.status !== "CANCELLED"
  );
  if (conflict) {
    toast.style.color = "#b91c1c";
    toast.textContent = `Double booking prevented: ${doc.name} is already booked at ${demoState.selectedSlot}.`;
    return;
  }

  const code = `APT-2026-000${demoState.appointments.length + 4}`;
  demoState.appointments.unshift({
    code,
    patient: pat,
    doctor: doc.name,
    spec: doc.spec,
    date,
    time: demoState.selectedSlot,
    reason,
    status: "CONFIRMED"
  });
  toast.style.color = "#0f766e";
  toast.textContent = `Confirmed ${code} with ${doc.name} on ${date} at ${demoState.selectedSlot}.`;
  document.getElementById("bookReason").value = "";
  renderAll();
}

function settleDemoBill(invoice) {
  const bill = demoState.bills.find(b => b.invoice === invoice);
  if (!bill) return;
  bill.paid = bill.total;
  bill.status = "PAID";
  renderAll();
}

function renderAll() {
  const appts = demoState.appointments;
  document.getElementById("kpiPatients").textContent = "5";
  document.getElementById("kpiDoctors").textContent = String(demoState.doctors.length);
  document.getElementById("kpiPending").textContent = String(appts.filter(a => a.status === "PENDING" || a.status === "CONFIRMED").length);
  document.getElementById("kpiCompleted").textContent = String(appts.filter(a => a.status === "COMPLETED").length);
  const collected = demoState.bills.reduce((acc, b) => acc + b.paid, 0);
  document.getElementById("kpiRevenue").textContent = "₹" + collected.toFixed(2);

  const apptBody = document.getElementById("apptTableBody");
  apptBody.innerHTML = appts
    .filter(a => demoState.role !== "PATIENT" || a.patient === "Arjun Rao")
    .map(a => `<tr>
      <td><b>${a.code}</b></td>
      <td>${a.patient}</td>
      <td>${a.doctor}</td>
      <td>${a.spec}</td>
      <td>${a.date}</td>
      <td>${a.time}</td>
      <td>${a.reason}</td>
      <td><span class="badge ${badgeClass(a.status)}">${a.status}</span></td>
    </tr>`).join("");

  const billBody = document.getElementById("billTableBody");
  billBody.innerHTML = demoState.bills.map(b => {
    const due = Math.max(0, b.total - b.paid).toFixed(2);
    return `<tr>
      <td><b>${b.invoice}</b></td>
      <td>${b.booking}</td>
      <td>${b.patient}</td>
      <td>₹${b.total.toFixed(2)}</td>
      <td>₹${b.paid.toFixed(2)}</td>
      <td>₹${due}</td>
      <td><span class="badge ${badgeClass(b.status)}">${b.status}</span></td>
      <td>${b.status !== "PAID" ? `<button class="btn btn-teal" onclick="settleDemoBill('${b.invoice}')">Mark Paid</button>` : "Settled"}</td>
    </tr>`;
  }).join("");
}

document.addEventListener("DOMContentLoaded", () => {
  const select = document.getElementById("bookDoctor");
  select.innerHTML = demoState.doctors.map(d => `<option value="${d.id}">${d.name} (${d.spec} · ₹${d.fee})</option>`).join("");
  document.getElementById("bookDate").value = new Date().toISOString().slice(0, 10);
  renderSlots();
  renderAll();
});
