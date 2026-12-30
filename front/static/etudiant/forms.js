/**
 * Utilitaires réutilisables de validation de formulaires, d'affichage d'erreurs API
 * (RFC 9457 ProblemDetail.errors) et de notifications toast Bootstrap 5.
 */

export function clearFormErrors(form) {
    if (!form) {
        return;
    }
    form.querySelectorAll(".is-invalid").forEach((el) => el.classList.remove("is-invalid"));
    form.querySelectorAll(".invalid-feedback").forEach((el) => {
        el.textContent = "";
    });
    const alertBox = form.querySelector(".form-general-alert");
    if (alertBox) {
        alertBox.textContent = "";
        alertBox.classList.add("d-none");
    }
}

function findFeedbackElement(input) {
    const group = input.closest(".mb-3, .col-12, .col-md-6, .col-md-4, .col-md-8, .field-group");
    if (group) {
        const feedback = group.querySelector(".invalid-feedback");
        if (feedback) {
            return feedback;
        }
    }
    const next = input.nextElementSibling;
    return next && next.classList.contains("invalid-feedback") ? next : null;
}

export function showFieldError(form, fieldName, message) {
    if (!form || !fieldName) {
        return false;
    }
    const input = form.querySelector(`[name="${CSS.escape(fieldName)}"]`)
        || form.querySelector(`[data-field="${CSS.escape(fieldName)}"]`);
    if (!input) {
        return false;
    }
    input.classList.add("is-invalid");
    const feedback = findFeedbackElement(input);
    if (feedback) {
        feedback.textContent = message;
    }
    return true;
}

export function showFormGeneralError(form, message) {
    if (!form) {
        return;
    }
    const alertBox = form.querySelector(".form-general-alert");
    if (alertBox) {
        alertBox.textContent = message;
        alertBox.classList.remove("d-none");
    }
}

export function applyApiFormErrors(form, apiError) {
    clearFormErrors(form);
    let firstInvalid = null;
    const unmatchedMessages = [];

    if (apiError && apiError.errors && typeof apiError.errors === "object") {
        for (const [field, message] of Object.entries(apiError.errors)) {
            const matched = showFieldError(form, field, String(message));
            if (matched && !firstInvalid) {
                firstInvalid = form.querySelector(`[name="${CSS.escape(field)}"]`)
                    || form.querySelector(`[data-field="${CSS.escape(field)}"]`);
            } else if (!matched) {
                unmatchedMessages.push(`${field} : ${message}`);
            }
        }
    }

    if (firstInvalid) {
        firstInvalid.focus();
    }

    if (unmatchedMessages.length > 0) {
        const summary = apiError.detail
            ? `${apiError.detail} (${unmatchedMessages.join(" ; ")})`
            : unmatchedMessages.join(" ; ");
        showFormGeneralError(form, summary);
    } else if (!firstInvalid) {
        const fallback = (apiError && (apiError.detail || apiError.title))
            || "Une erreur est survenue lors de l'envoi du formulaire.";
        showFormGeneralError(form, fallback);
    }
}

export function setSubmitting(button, isLoading, defaultLabel, loadingLabel = "Envoi en cours…") {
    if (!button) {
        return;
    }
    button.disabled = isLoading;
    button.replaceChildren();
    if (isLoading) {
        const spinner = document.createElement("span");
        spinner.className = "spinner-border spinner-border-sm me-2";
        spinner.setAttribute("role", "status");
        spinner.setAttribute("aria-hidden", "true");
        button.append(spinner, document.createTextNode(loadingLabel));
    } else {
        button.textContent = defaultLabel;
    }
}

export function showToast(message, variant = "success") {
    const container = document.getElementById("toast-container");
    if (!container) {
        return;
    }

    const bgClass = variant === "danger"
        ? "text-bg-danger"
        : variant === "warning"
            ? "text-bg-warning"
            : "text-bg-success";

    const toastEl = document.createElement("div");
    toastEl.className = `toast align-items-center ${bgClass} border-0`;
    toastEl.setAttribute("role", variant === "danger" ? "alert" : "status");
    toastEl.setAttribute("aria-live", variant === "danger" ? "assertive" : "polite");
    toastEl.setAttribute("aria-atomic", "true");

    const flex = document.createElement("div");
    flex.className = "d-flex";

    const body = document.createElement("div");
    body.className = "toast-body";
    body.textContent = message;

    const closeBtn = document.createElement("button");
    closeBtn.type = "button";
    closeBtn.className = variant === "warning"
        ? "btn-close me-2 m-auto"
        : "btn-close btn-close-white me-2 m-auto";
    closeBtn.setAttribute("data-bs-dismiss", "toast");
    closeBtn.setAttribute("aria-label", "Fermer");

    flex.append(body, closeBtn);
    toastEl.append(flex);
    container.append(toastEl);

    if (window.bootstrap && window.bootstrap.Toast) {
        const toast = new window.bootstrap.Toast(toastEl, { delay: 4500 });
        toastEl.addEventListener("hidden.bs.toast", () => toastEl.remove());
        toast.show();
    } else {
        toastEl.classList.add("show");
        window.setTimeout(() => toastEl.remove(), 4500);
    }
}

export function isValidHttpUrl(rawUrl, maxLength = 2048) {
    if (!rawUrl || typeof rawUrl !== "string") {
        return false;
    }
    const trimmed = rawUrl.trim();
    if (!trimmed || trimmed.length > maxLength || /\s/.test(trimmed)) {
        return false;
    }
    try {
        const parsed = new URL(trimmed);
        return (parsed.protocol === "http:" || parsed.protocol === "https:")
            && Boolean(parsed.hostname)
            && !parsed.username
            && !parsed.password;
    } catch {
        return false;
    }
}
