/* SIMConnect dynamic activation workflow */
(() => {
  "use strict";
  const api = window.SIMConnectAPI;
  const totalSteps = 5;
  let currentStep = 1;
  const completed = new Set();
  let busy = false;
  const forms = [...document.querySelectorAll("form[data-panel]")];
  const progressSteps = [...document.querySelectorAll(".progress-step")];
  const progressLine = document.getElementById("progressLine");
  const message = document.getElementById("activationMessage");
  const completion = document.getElementById("completionCard");
  const introTitle = document.getElementById("stepTitle");
  const introDescription = document.getElementById("stepDescription");
  const titles = ["Let's validate your SIM", "Verify your basic details", "Confirm your personal details", "Add your address", "Verify your identity"];
  const descriptions = ["Enter your SIM number and service number to begin.", "We will compare your email and date of birth with the customer record.", "Confirm that your name and email match the registered customer.", "Save the address against your customer record.", "Complete the final identity check and activate your SIM."];

  function showMessage(text, type = "success") {
    message.textContent = text;
    message.className = `message-box ${type}`;
    message.hidden = false;
  }
  function hideMessage() { message.hidden = true; message.textContent = ""; }
  function renderProgress() {
    progressSteps.forEach((item) => {
      const n = Number(item.dataset.step);
      item.classList.toggle("completed", completed.has(n));
      item.classList.toggle("active", n === currentStep && !completed.has(n));
      const number = item.querySelector(".progress-number");
      if (number) number.textContent = completed.has(n) ? "✓" : String(n);
    });
    if (progressLine) progressLine.style.width = `${(completed.size / totalSteps) * 100}%`;
  }
  function showStep(step) {
    currentStep = step;
    forms.forEach(form => { form.hidden = Number(form.dataset.panel) !== step; });
    if (introTitle) introTitle.textContent = titles[step - 1];
    if (introDescription) introDescription.textContent = descriptions[step - 1];
    if (completion) completion.hidden = true;
    renderProgress();
  }
  function getData(form) { return Object.fromEntries(new FormData(form).entries()); }
  function renderActivationOffers(offers) {
    const wrapper = document.getElementById("activationOffers");
    const list = document.getElementById("activationOffersList");
    list.replaceChildren();
    wrapper.hidden = false;
    if (!Array.isArray(offers) || offers.length === 0) {
      list.textContent = "No offers are currently attached to this SIM.";
      return;
    }
    offers.forEach(offer => {
      const card = document.createElement("article"); card.className = "offer-card";
      const title = document.createElement("h3"); title.textContent = offer.offerName || "SIM Offer";
      const price = document.createElement("div"); price.className = "offer-price"; price.textContent = `₹${offer.cost ?? "—"}`;
      const details = document.createElement("p"); details.textContent = `${offer.callQty ?? "—"} calls · ${offer.dataQty ?? "—"} data units · ${offer.duration ?? "—"} days`;
      card.append(title, price, details); list.append(card);
    });
  }
  const actions = {
    simForm: async data => { const offers = await api.validateSim(data); renderActivationOffers(offers); return "SIM verified. Select from the offers below and continue."; },
    basicForm: async data => { await api.validateBasicDetails(data); return "Basic details verified successfully."; },
    personalForm: async data => { await api.validatePersonalDetails(data); return "Personal details verified successfully."; },
    addressForm: async data => { await api.updateAddress(data); return "Address saved successfully."; },
    idForm: async data => { await api.validateIdentity(data); return "Identity verified. Your SIM has been activated successfully."; }
  };

  forms.forEach((form, index) => {
    form.addEventListener("submit", async event => {
      event.preventDefault();
      if (busy || Number(form.dataset.panel) !== currentStep || !form.reportValidity()) return;
      busy = true; hideMessage();
      const button = form.querySelector('[type="submit"]');
      const original = button.innerHTML;
      button.disabled = true; button.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Processing...';
      try {
        const resultMessage = await actions[form.id](getData(form));
        completed.add(currentStep);
        if (currentStep === totalSteps) {
          forms.forEach(f => f.hidden = true);
          if (completion) completion.hidden = false;
          renderProgress();
          showMessage(resultMessage, "success");
        } else {
          showMessage(resultMessage, "success");
          showStep(currentStep + 1);
        }
      } catch (error) {
        showMessage(error.message || "Verification failed. Please check your details.", "error");
      } finally {
        busy = false; button.disabled = false; button.innerHTML = original;
      }
    });
  });

  // Keep the address and final identity values consistent during the demo flow.
  const addressId = document.getElementById("addressUniqueId");
  const identityId = document.getElementById("identityNumber");
  addressId?.addEventListener("input", () => { identityId.value = addressId.value; });
  document.getElementById("addressUniqueId")?.addEventListener("change", () => { identityId.value = addressId.value; });
  const addressDob = document.getElementById("dob");
  const identityDob = document.getElementById("identityDob");
  addressDob?.addEventListener("change", () => { if (identityDob) identityDob.value = addressDob.value; });
  document.getElementById("firstName")?.addEventListener("change", e => { document.getElementById("identityFirstName").value = e.target.value; });
  document.getElementById("lastName")?.addEventListener("change", e => { document.getElementById("identityLastName").value = e.target.value; });

  document.getElementById("startAgain")?.addEventListener("click", () => {
    forms.forEach(form => form.reset()); completed.clear();
    document.getElementById("activationOffers").hidden = true;
    showStep(1); hideMessage();
  });

  // Render the public offers area from the database-backed endpoint.
  async function loadOffers() {
    const container = document.getElementById("offersContainer");
    if (!container) return;
    try {
      const offers = await api.getOffers();
      container.replaceChildren();
      if (!offers.length) { container.textContent = "No plans are currently available."; return; }
      offers.forEach(offer => {
        const card = document.createElement("article"); card.className = "offer-card";
        const icon = document.createElement("div"); icon.className = "offer-icon"; icon.innerHTML = '<i class="fa-solid fa-signal"></i>';
        const title = document.createElement("h3"); title.textContent = offer.offerName || "SIM Plan";
        const price = document.createElement("div"); price.className = "offer-price"; price.textContent = `₹${offer.cost ?? "—"}`;
        const features = document.createElement("ul");
        [`${offer.callQty ?? "—"} calls`, `${offer.dataQty ?? "—"} data units`, `${offer.duration ?? "—"} days validity`].forEach(value => { const li = document.createElement("li"); li.textContent = value; features.append(li); });
        card.append(icon, title, price, features); container.append(card);
      });
    } catch (error) { container.textContent = error.message; }
  }

  const menuToggle = document.getElementById("menuToggle");
  const navMenu = document.getElementById("navMenu");
  menuToggle?.addEventListener("click", () => navMenu?.classList.toggle("open"));
  navMenu?.querySelectorAll("a").forEach(link => link.addEventListener("click", () => navMenu.classList.remove("open")));
  document.querySelectorAll('input[inputmode="numeric"]').forEach(input => input.addEventListener("input", () => { input.value = input.value.replace(/\D/g, ""); }));
  showStep(1); loadOffers();
})();
