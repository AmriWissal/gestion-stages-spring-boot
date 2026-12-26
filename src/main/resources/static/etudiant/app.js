import { del, get, logout, post, put } from "./api.js";
import {
    applyApiFormErrors,
    clearFormErrors,
    isValidHttpUrl,
    setSubmitting,
    showFieldError,
    showToast
} from "./forms.js";

const STATUT_STAGE_LABELS = {
    EN_ATTENTE_AFFECTATION: { label: "En attente d'affectation", css: "badge-amber" },
    EN_COURS: { label: "En cours", css: "badge-teal" },
    TERMINE: { label: "Terminé", css: "badge-navy" },
    ANNULE: { label: "Annulé", css: "badge-rose" }
};

const STATUT_ETAPE_LABELS = {
    A_FAIRE: { label: "À faire", css: "badge-slate", markerClass: "" },
    DECLAREE: { label: "Déclarée", css: "badge-blue", markerClass: "is-declaree" },
    VALIDEE: { label: "Validée", css: "badge-teal", markerClass: "is-validee" },
    REJETEE: { label: "À reprendre", css: "badge-rose", markerClass: "is-rejetee" }
};

const STATUT_REUNION_LABELS = {
    DEMANDEE: { label: "En attente", css: "badge-amber" },
    PLANIFIEE: { label: "Planifiée", css: "badge-blue" },
    TENUE: { label: "Tenue", css: "badge-teal" },
    ANNULEE: { label: "Annulée", css: "badge-slate" },
    REFUSEE: { label: "Refusée", css: "badge-rose" }
};

const TYPE_OBSERVATION_LABELS = {
    OBSERVATION: { label: "Observation", css: "badge-blue", cardClass: "is-observation" },
    RECOMMANDATION: { label: "Recommandation", css: "badge-teal", cardClass: "is-recommandation" }
};

const state = {
    hasEncadrant: false,
    stageEnCours: false,
    etapes: [],
    livrables: [],
    reunions: [],
    editingLivrableId: null,
    deletingLivrable: null,
    deleteModal: null
};

const dateFormatter = new Intl.DateTimeFormat("fr-FR", {
    day: "2-digit",
    month: "long",
    year: "numeric"
});

const dateTimeFormatter = new Intl.DateTimeFormat("fr-FR", {
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit"
});

function formatDateOnly(isoDate) {
    if (!isoDate || typeof isoDate !== "string") {
        return "Non définie";
    }
    const match = isoDate.match(/^(\d{4})-(\d{2})-(\d{2})/);
    if (!match) {
        return isoDate;
    }
    const date = new Date(Number(match[1]), Number(match[2]) - 1, Number(match[3]));
    return Number.isNaN(date.getTime()) ? isoDate : dateFormatter.format(date);
}

function formatDateTime(isoDateTime) {
    if (!isoDateTime || typeof isoDateTime !== "string") {
        return null;
    }
    const date = new Date(isoDateTime);
    return Number.isNaN(date.getTime()) ? isoDateTime : dateTimeFormatter.format(date);
}

function safeWebUrl(rawUrl) {
    if (!rawUrl || typeof rawUrl !== "string") {
        return null;
    }
    try {
        const parsed = new URL(rawUrl.trim());
        if (parsed.protocol === "http:" || parsed.protocol === "https:") {
            return parsed.href;
        }
    } catch {
        // URL invalide
    }
    return null;
}

function safeMailto(email) {
    if (!email || typeof email !== "string") {
        return null;
    }
    const trimmed = email.trim();
    return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmed) ? `mailto:${trimmed}` : null;
}

function el(tag, className, text) {
    const node = document.createElement(tag);
    if (className) {
        node.className = className;
    }
    if (text !== undefined && text !== null) {
        node.textContent = String(text);
    }
    return node;
}

function createBadge(meta, fallbackText) {
    const info = meta || { label: fallbackText || "Inconnu", css: "badge-slate" };
    return el("span", `badge badge-statut ${info.css}`, info.label);
}

function addInfoRow(list, label, value, linkHref = null) {
    if (!value) {
        return;
    }
    const item = el("li");
    item.append(el("span", "info-label", `${label} : `));
    if (linkHref) {
        const link = el("a", "link-success text-decoration-underline", value);
        link.href = linkHref;
        item.append(link);
    } else {
        item.append(el("span", "", value));
    }
    list.append(item);
}

function setVisible(id, visible) {
    const element = document.getElementById(id);
    if (element) {
        element.classList.toggle("d-none", !visible);
    }
}

function showView(viewName) {
    setVisible("state-loading", viewName === "loading");
    setVisible("state-error", viewName === "error");
    setVisible("state-no-stage", viewName === "no-stage");
    setVisible("dashboard-content", viewName === "dashboard");
}

function pluralize(count, singular, plural) {
    return `${count} ${count > 1 ? plural : singular}`;
}

function renderInlineError(container, error, onRetry) {
    container.replaceChildren();
    const alert = el("div", "alert alert-warning d-flex flex-wrap justify-content-between align-items-center gap-2 mb-0");
    alert.setAttribute("role", "alert");
    alert.append(el("span", "", error.detail || "Impossible de charger cette section."));
    const retryBtn = el("button", "btn btn-sm btn-outline-dark", "Réessayer");
    retryBtn.type = "button";
    retryBtn.addEventListener("click", onRetry);
    alert.append(retryBtn);
    container.append(alert);
}

function renderEmptyState(container, message) {
    container.replaceChildren(el("div", "empty-state", message));
}

function findEtapeLabel(etapeId) {
    if (etapeId === null || etapeId === undefined) {
        return null;
    }
    const match = state.etapes.find((etape) => Number(etape.id) === Number(etapeId));
    return match ? `Étape ${match.ordre} : ${match.libelle}` : `Étape #${etapeId}`;
}

// ------------------------------------------------------------------ Profil & Stage (#31)

function renderProfil(profil) {
    const nameEl = document.getElementById("nav-student-name");
    const roleEl = document.getElementById("nav-student-role");
    if (nameEl) {
        const fullName = [profil.prenom, profil.nom].filter(Boolean).join(" ").trim();
        nameEl.textContent = fullName || profil.email || "Étudiant";
    }
    if (roleEl && profil.role) {
        roleEl.textContent = profil.role;
    }
}

function renderStage(stage) {
    const sujetEl = document.getElementById("stage-sujet");
    const descriptionEl = document.getElementById("stage-description");
    const periodeEl = document.getElementById("stage-periode");
    const statutBadgeEl = document.getElementById("stage-statut-badge");
    const progressBarEl = document.getElementById("stage-progress-bar");
    const progressLabelEl = document.getElementById("stage-progress-label");
    const progressWrapperEl = document.getElementById("stage-progress-wrapper");

    sujetEl.textContent = stage.sujet || "Stage sans titre";
    descriptionEl.textContent = stage.description || "Aucune description renseignée.";
    periodeEl.textContent = `Période : du ${formatDateOnly(stage.dateDebut)} au ${formatDateOnly(stage.dateFin)}`;

    const statutMeta = STATUT_STAGE_LABELS[stage.statut] || { label: stage.statut || "Inconnu", css: "badge-slate" };
    statutBadgeEl.className = `badge badge-statut ${statutMeta.css}`;
    statutBadgeEl.textContent = statutMeta.label;

    // Le serveur refuse toute écriture hors d'un stage en cours : la page n'affiche pas ces actions
    state.stageEnCours = stage.statut === "EN_COURS";
    setVisible("livrable-form-panel", state.stageEnCours);
    setVisible("livrable-not-en-cours", !state.stageEnCours);
    setVisible("section-avancement", state.stageEnCours);

    const taux = Math.max(0, Math.min(100, Number(stage.tauxAvancement) || 0));
    progressBarEl.style.width = `${taux}%`;
    progressLabelEl.textContent = `${taux} %`;
    progressWrapperEl.setAttribute("aria-valuenow", String(taux));

    const entrepriseList = document.getElementById("stage-entreprise-list");
    entrepriseList.replaceChildren();
    if (stage.entreprise) {
        const ent = stage.entreprise;
        addInfoRow(entrepriseList, "Raison sociale", ent.raisonSociale);
        addInfoRow(entrepriseList, "Secteur", ent.secteur);
        addInfoRow(entrepriseList, "Adresse", [ent.adresse, ent.ville].filter(Boolean).join(", "));
        addInfoRow(entrepriseList, "Contact", ent.emailContact, safeMailto(ent.emailContact));
        addInfoRow(entrepriseList, "Tuteur", ent.tuteurNom);
    } else {
        entrepriseList.append(el("li", "text-muted", "Informations de l'entreprise non disponibles."));
    }

    const encadrantBox = document.getElementById("stage-encadrant-content");
    encadrantBox.replaceChildren();
    state.hasEncadrant = Boolean(stage.encadrant);
    setVisible("reunion-no-encadrant", !state.hasEncadrant);
    setVisible("reunion-form-panel", state.hasEncadrant);
    if (stage.encadrant) {
        const enc = stage.encadrant;
        const list = el("ul", "info-list");
        const fullName = [enc.prenom, enc.nom].filter(Boolean).join(" ").trim();
        addInfoRow(list, "Nom", fullName);
        addInfoRow(list, "E-mail", enc.email, safeMailto(enc.email));
        addInfoRow(list, "Département", enc.departement);
        addInfoRow(list, "Grade", enc.grade);
        encadrantBox.append(list);
    } else {
        const wrapper = el("div", "d-flex flex-column align-items-start gap-2");
        wrapper.append(el("span", "badge badge-statut badge-amber", "Non encore affecté"));
        wrapper.append(el("p", "mb-0 text-muted small",
            "L'administration pédagogique vous attribuera prochainement un enseignant encadrant."));
        encadrantBox.append(wrapper);
    }
}

// ------------------------------------------------------------------ Étapes (#31)

function populateEtapeSelect() {
    const select = document.getElementById("livrable-etapeId");
    if (!select) {
        return;
    }
    const previousValue = select.value;
    select.replaceChildren();
    const defaultOption = el("option", "", "Aucune étape spécifique");
    defaultOption.value = "";
    select.append(defaultOption);

    for (const etape of state.etapes) {
        const option = el("option", "", `Étape ${etape.ordre} : ${etape.libelle}`);
        option.value = String(etape.id);
        select.append(option);
    }

    if (previousValue && state.etapes.some((e) => String(e.id) === previousValue)) {
        select.value = previousValue;
    }
}

function renderEtapes(etapes) {
    const body = document.getElementById("etapes-body");
    const countEl = document.getElementById("etapes-count");
    const sorted = [...etapes].sort((a, b) => (a.ordre ?? 0) - (b.ordre ?? 0));
    state.etapes = sorted;
    populateEtapeSelect();
    countEl.textContent = pluralize(sorted.length, "étape", "étapes");

    if (!sorted.length) {
        renderEmptyState(body, "Aucune étape n'est encore définie pour ce stage.");
        return;
    }

    const timeline = el("ol", "etapes-timeline");

    for (const etape of sorted) {
        const meta = STATUT_ETAPE_LABELS[etape.statut] || {
            label: etape.statut || "Inconnu",
            css: "badge-slate",
            markerClass: ""
        };
        const item = el("li", `etape-item ${meta.markerClass}`.trim());
        item.append(el("span", "etape-marker", etape.ordre ?? "•"));

        const card = el("div", "etape-card");
        const header = el("div", "d-flex flex-wrap justify-content-between align-items-start gap-2 mb-1");
        header.append(el("h3", "h6 fw-bold mb-0", etape.libelle || `Étape ${etape.ordre ?? ""}`));
        header.append(createBadge(meta, etape.statut));
        card.append(header);

        if (etape.description) {
            card.append(el("p", "small text-muted mb-2", etape.description));
        }

        const metaLine = el("div", "d-flex flex-wrap gap-3 small text-muted");
        if (etape.dateEcheance) {
            metaLine.append(el("span", "", `Échéance : ${formatDateOnly(etape.dateEcheance)}`));
        }
        if (etape.dateValidation) {
            metaLine.append(el("span", "text-success fw-semibold",
                `Validée le : ${formatDateTime(etape.dateValidation)}`));
        }
        if (metaLine.childNodes.length) {
            card.append(metaLine);
        }

        if (etape.motifRejet) {
            card.append(el("p", "small text-danger fw-semibold mt-2 mb-0",
                `Motif de reprise : ${etape.motifRejet}`));
        }

        if (state.stageEnCours && (etape.statut === "A_FAIRE" || etape.statut === "REJETEE")) {
            const declareBtn = el("button", "btn btn-sm btn-outline-success mt-2", "Déclarer cette étape terminée");
            declareBtn.type = "button";
            declareBtn.addEventListener("click", () => handleDeclarerEtape(etape, declareBtn));
            card.append(declareBtn);
        }

        item.append(card);
        timeline.append(item);
    }

    body.replaceChildren(timeline);
}

async function handleDeclarerEtape(etape, button) {
    const defaultLabel = "Déclarer cette étape terminée";
    setSubmitting(button, true, defaultLabel, "Envoi en cours…");
    try {
        await post(`/api/etudiant/etapes/${etape.id}/declaration`);
        showToast("Étape déclarée. Votre encadrant peut maintenant la valider.", "success");
        await loadSection("/api/etudiant/stage/etapes", "etapes-body", renderEtapes);
    } catch (error) {
        if (error.status === 401) {
            return;
        }
        setSubmitting(button, false, defaultLabel);
        showToast(error.detail || "Impossible de déclarer cette étape.", "danger");
    }
}

// ------------------------------------------------------------------ Livrables CRUD (#32)

function resetLivrableForm() {
    const form = document.getElementById("livrable-form");
    const titleEl = document.getElementById("livrable-form-title");
    const submitBtn = document.getElementById("livrable-submit-btn");
    const cancelBtn = document.getElementById("livrable-cancel-btn");

    state.editingLivrableId = null;
    form.reset();
    clearFormErrors(form);
    titleEl.textContent = "Déposer un livrable";
    setSubmitting(submitBtn, false, "Déposer le livrable");
    cancelBtn.classList.add("d-none");

    document.querySelectorAll(".livrable-card.is-editing")
        .forEach((card) => card.classList.remove("is-editing"));
}

function enterEditLivrable(livrable) {
    const form = document.getElementById("livrable-form");
    const titleEl = document.getElementById("livrable-form-title");
    const submitBtn = document.getElementById("livrable-submit-btn");
    const cancelBtn = document.getElementById("livrable-cancel-btn");

    state.editingLivrableId = livrable.id;
    clearFormErrors(form);
    form.elements.titre.value = livrable.titre || "";
    form.elements.url.value = livrable.url || "";
    form.elements.description.value = livrable.description || "";
    form.elements.etapeId.value = livrable.etapeId ? String(livrable.etapeId) : "";

    titleEl.textContent = "Modifier le livrable";
    setSubmitting(submitBtn, false, "Enregistrer les modifications");
    cancelBtn.classList.remove("d-none");

    renderLivrables(state.livrables);
    form.scrollIntoView({ behavior: "smooth", block: "center" });
    form.elements.titre.focus();
}

function openDeleteModal(livrable) {
    state.deletingLivrable = livrable;
    document.getElementById("delete-livrable-name").textContent = livrable.titre || `Livrable #${livrable.id}`;
    const errBox = document.getElementById("delete-livrable-error");
    errBox.textContent = "";
    errBox.classList.add("d-none");

    const confirmBtn = document.getElementById("confirm-delete-livrable-btn");
    setSubmitting(confirmBtn, false, "Supprimer");

    if (!state.deleteModal && window.bootstrap && window.bootstrap.Modal) {
        state.deleteModal = new window.bootstrap.Modal(document.getElementById("delete-livrable-modal"));
    }
    state.deleteModal?.show();
}

function selectLivrableForAvancement(livrableId) {
    const select = document.getElementById("avancement-livrableId");
    const section = document.getElementById("section-avancement");
    if (select && livrableId !== null && livrableId !== undefined) {
        select.value = String(livrableId);
        updateAvancementHint();
    }
    section?.scrollIntoView({ behavior: "smooth", block: "start" });
    document.getElementById("avancement-pourcentage")?.focus();
}

function updateAvancementHint() {
    const select = document.getElementById("avancement-livrableId");
    const hint = document.getElementById("avancement-pourcentage-hint");
    const input = document.getElementById("avancement-pourcentage");
    if (!select || !hint || !input) {
        return;
    }
    const selected = state.livrables.find((l) => String(l.id) === select.value);
    if (!selected) {
        hint.textContent = "";
        return;
    }
    const current = Number(selected.pourcentageCourant) || 0;
    hint.textContent = `Minimum autorisé : ${current} % (avancement actuel).`;
    input.min = String(current);
    if (!input.value) {
        input.placeholder = `Ex. ${Math.min(100, current + 10)}`;
    }
}

function populateAvancementLivrableSelect() {
    const select = document.getElementById("avancement-livrableId");
    const emptyBox = document.getElementById("avancement-no-livrable");
    const formWrapper = document.getElementById("avancement-form-wrapper");
    if (!select || !emptyBox || !formWrapper) {
        return;
    }

    const hasLivrables = state.livrables.length > 0;
    emptyBox.classList.toggle("d-none", hasLivrables);
    formWrapper.classList.toggle("d-none", !hasLivrables);

    const previousValue = select.value;
    select.replaceChildren();
    for (const livrable of state.livrables) {
        const option = el(
            "option",
            "",
            `${livrable.titre} (${Number(livrable.pourcentageCourant) || 0} %)`);
        option.value = String(livrable.id);
        select.append(option);
    }

    if (previousValue && state.livrables.some((l) => String(l.id) === previousValue)) {
        select.value = previousValue;
    }
    updateAvancementHint();
}

function renderLivrables(livrables) {
    const body = document.getElementById("livrables-body");
    const countEl = document.getElementById("livrables-count");
    state.livrables = Array.isArray(livrables) ? livrables : [];
    populateAvancementLivrableSelect();
    countEl.textContent = pluralize(state.livrables.length, "livrable", "livrables");

    if (!state.livrables.length) {
        renderEmptyState(body, state.stageEnCours
            ? "Aucun livrable déposé pour le moment. Utilisez le formulaire ci-dessus pour ajouter votre premier livrable."
            : "Aucun livrable déposé.");
        return;
    }

    const list = el("div", "d-grid gap-3");
    for (const livrable of state.livrables) {
        const isEditing = Number(state.editingLivrableId) === Number(livrable.id);
        const card = el("article", `livrable-card${isEditing ? " is-editing" : ""}`);

        const header = el("div", "d-flex flex-wrap justify-content-between align-items-start gap-2 mb-2");
        const titleGroup = el("div", "d-flex flex-wrap align-items-center gap-2");
        titleGroup.append(el("h3", "h6 fw-bold mb-0", livrable.titre || "Livrable"));
        titleGroup.append(el("span", "badge badge-statut badge-teal",
            `${Number(livrable.pourcentageCourant) || 0} %`));
        header.append(titleGroup);

        const actions = el("div", "d-flex flex-wrap gap-2");
        const progressBtn = el("button", "btn btn-sm btn-outline-success", "Déclarer avancement");
        progressBtn.type = "button";
        progressBtn.addEventListener("click", () => selectLivrableForAvancement(livrable.id));

        const editBtn = el("button", "btn btn-sm btn-outline-primary", "Modifier");
        editBtn.type = "button";
        editBtn.addEventListener("click", () => enterEditLivrable(livrable));

        const deleteBtn = el("button", "btn btn-sm btn-outline-danger", "Supprimer");
        deleteBtn.type = "button";
        deleteBtn.addEventListener("click", () => openDeleteModal(livrable));

        actions.append(progressBtn, editBtn, deleteBtn);
        if (state.stageEnCours) {
            header.append(actions);
        }
        card.append(header);

        const meta = el("div", "d-flex flex-wrap gap-3 small text-muted mb-2");
        const safeUrl = safeWebUrl(livrable.url);
        if (safeUrl) {
            const link = el("a", "link-success text-decoration-underline fw-semibold", "Ouvrir le lien du livrable");
            link.href = safeUrl;
            link.target = "_blank";
            link.rel = "noopener noreferrer";
            meta.append(link);
        }
        if (livrable.dateDepot) {
            meta.append(el("span", "", `Déposé le : ${formatDateTime(livrable.dateDepot)}`));
        }
        const etapeLabel = findEtapeLabel(livrable.etapeId);
        if (etapeLabel) {
            meta.append(el("span", "", etapeLabel));
        }
        if (meta.childNodes.length) {
            card.append(meta);
        }

        if (livrable.description) {
            card.append(el("p", "small mb-2", livrable.description));
        }

        const avancements = Array.isArray(livrable.avancements) ? livrable.avancements : [];
        if (avancements.length > 0) {
            const histTitle = el("p", "small fw-semibold text-muted mb-2 mt-3",
                `Historique d'avancement (${avancements.length})`);
            card.append(histTitle);
            const histList = el("ul", "avancement-history");
            for (const av of [...avancements].reverse()) {
                const item = el("li", "avancement-history-item");
                const top = el("div", "d-flex flex-wrap justify-content-between gap-2 mb-1");
                top.append(el("strong", "", `${av.pourcentage} %`));
                if (av.dateDeclaration) {
                    top.append(el("span", "text-muted small", formatDateTime(av.dateDeclaration)));
                }
                item.append(top);
                item.append(el("div", "", av.commentaire || ""));
                if (av.difficultes) {
                    item.append(el("div", "text-muted small mt-1", `Difficultés : ${av.difficultes}`));
                }
                histList.append(item);
            }
            card.append(histList);
        }

        list.append(card);
    }

    body.replaceChildren(list);
}

function validateLivrableForm(form) {
    let valid = true;
    const titre = form.elements.titre.value.trim();
    const url = form.elements.url.value.trim();
    const description = form.elements.description.value.trim();

    if (!titre) {
        showFieldError(form, "titre", "Le titre est obligatoire.");
        valid = false;
    } else if (titre.length > 255) {
        showFieldError(form, "titre", "Le titre ne doit pas dépasser 255 caractères.");
        valid = false;
    }

    if (!url) {
        showFieldError(form, "url", "Le lien est obligatoire.");
        valid = false;
    } else if (url.length > 2048) {
        showFieldError(form, "url", "Le lien ne doit pas dépasser 2048 caractères.");
        valid = false;
    } else if (!isValidHttpUrl(url, 2048)) {
        showFieldError(form, "url", "Le lien doit être une URL HTTP ou HTTPS valide.");
        valid = false;
    }

    if (description.length > 4000) {
        showFieldError(form, "description", "La description ne doit pas dépasser 4000 caractères.");
        valid = false;
    }

    return valid;
}

async function handleLivrableSubmit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const submitBtn = document.getElementById("livrable-submit-btn");
    const isEdit = state.editingLivrableId !== null;
    const defaultLabel = isEdit ? "Enregistrer les modifications" : "Déposer le livrable";

    clearFormErrors(form);
    if (!validateLivrableForm(form)) {
        form.querySelector(".is-invalid")?.focus();
        return;
    }

    const etapeRaw = form.elements.etapeId.value;
    const descTrimmed = form.elements.description.value.trim();
    const payload = {
        titre: form.elements.titre.value.trim(),
        url: form.elements.url.value.trim(),
        description: descTrimmed || null,
        etapeId: etapeRaw ? Number(etapeRaw) : null
    };

    setSubmitting(submitBtn, true, defaultLabel, isEdit ? "Enregistrement…" : "Dépôt en cours…");
    try {
        if (isEdit) {
            await put(`/api/etudiant/livrables/${state.editingLivrableId}`, payload);
            showToast("Livrable mis à jour avec succès.", "success");
        } else {
            await post("/api/etudiant/livrables", payload);
            showToast("Livrable déposé avec succès.", "success");
        }
        resetLivrableForm();
        await loadSection("/api/etudiant/livrables", "livrables-body", renderLivrables);
    } catch (error) {
        if (error.status === 401) {
            return;
        }
        setSubmitting(submitBtn, false, defaultLabel);
        applyApiFormErrors(form, error);
    }
}

async function handleConfirmDeleteLivrable() {
    const livrable = state.deletingLivrable;
    if (!livrable) {
        return;
    }
    const confirmBtn = document.getElementById("confirm-delete-livrable-btn");
    const errBox = document.getElementById("delete-livrable-error");
    errBox.classList.add("d-none");
    errBox.textContent = "";

    setSubmitting(confirmBtn, true, "Supprimer", "Suppression…");
    try {
        await del(`/api/etudiant/livrables/${livrable.id}`);
        if (Number(state.editingLivrableId) === Number(livrable.id)) {
            resetLivrableForm();
        }
        state.deletingLivrable = null;
        state.deleteModal?.hide();
        showToast("Livrable supprimé avec succès.", "success");
        await loadSection("/api/etudiant/livrables", "livrables-body", renderLivrables);
    } catch (error) {
        if (error.status === 401) {
            return;
        }
        setSubmitting(confirmBtn, false, "Supprimer");
        errBox.textContent = error.detail || "Impossible de supprimer ce livrable.";
        errBox.classList.remove("d-none");
    }
}

// ------------------------------------------------------------------ Avancement (#32)

function validateAvancementForm(form) {
    let valid = true;
    const livrableId = form.elements.livrableId.value;
    const rawPct = form.elements.pourcentage.value.trim();
    const commentaire = form.elements.commentaire.value.trim();
    const difficultes = form.elements.difficultes.value.trim();

    if (!livrableId) {
        showFieldError(form, "livrableId", "Veuillez sélectionner un livrable.");
        valid = false;
    }

    if (rawPct === "") {
        showFieldError(form, "pourcentage", "Le pourcentage est obligatoire.");
        valid = false;
    } else {
        const pct = Number(rawPct);
        if (!Number.isInteger(pct) || pct < 0 || pct > 100) {
            showFieldError(form, "pourcentage", "Le pourcentage doit être un entier entre 0 et 100.");
            valid = false;
        } else {
            const selected = state.livrables.find((l) => String(l.id) === livrableId);
            const current = selected ? Number(selected.pourcentageCourant) || 0 : 0;
            if (pct < current) {
                showFieldError(form, "pourcentage",
                    `Le pourcentage ne peut pas être inférieur à ${current} %.`);
                valid = false;
            }
        }
    }

    if (!commentaire) {
        showFieldError(form, "commentaire", "Le commentaire est obligatoire.");
        valid = false;
    } else if (commentaire.length > 4000) {
        showFieldError(form, "commentaire", "Le commentaire ne doit pas dépasser 4000 caractères.");
        valid = false;
    }

    if (difficultes.length > 4000) {
        showFieldError(form, "difficultes", "Les difficultés ne doivent pas dépasser 4000 caractères.");
        valid = false;
    }

    return valid;
}

async function handleAvancementSubmit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const submitBtn = document.getElementById("avancement-submit-btn");
    const defaultLabel = "Enregistrer l'avancement";

    clearFormErrors(form);
    if (!validateAvancementForm(form)) {
        form.querySelector(".is-invalid")?.focus();
        return;
    }

    const livrableId = form.elements.livrableId.value;
    const diffTrimmed = form.elements.difficultes.value.trim();
    const payload = {
        pourcentage: Number(form.elements.pourcentage.value.trim()),
        commentaire: form.elements.commentaire.value.trim(),
        difficultes: diffTrimmed || null
    };

    setSubmitting(submitBtn, true, defaultLabel, "Enregistrement…");
    try {
        await post(`/api/etudiant/livrables/${livrableId}/avancements`, payload);
        form.reset();
        clearFormErrors(form);
        showToast("Avancement enregistré avec succès.", "success");

        // Met à jour l'historique persisté et le taux d'avancement global du stage sans rechargement
        await Promise.allSettled([
            loadSection("/api/etudiant/livrables", "livrables-body", renderLivrables),
            refreshStageSummary()
        ]);
    } catch (error) {
        if (error.status === 401) {
            return;
        }
        applyApiFormErrors(form, error);
    } finally {
        setSubmitting(submitBtn, false, defaultLabel);
    }
}

async function refreshStageSummary() {
    try {
        const stage = await get("/api/etudiant/stage");
        if (stage) {
            renderStage(stage);
        }
    } catch (error) {
        if (error.status === 401) {
            return;
        }
        showToast("Avancement enregistré, mais impossible d'actualiser le résumé du stage.", "warning");
    }
}

// ------------------------------------------------------------------ Réunions & Observations (#31, #48)

function updatePendingReunionNote() {
    const hasPending = state.reunions.some((r) => r.statut === "DEMANDEE");
    setVisible("reunion-pending-note", hasPending);
}

function validateReunionForm(form) {
    let valid = true;
    const objet = form.elements.objet.value.trim();
    const ordreDuJour = form.elements.ordreDuJour.value.trim();
    const creneauRaw = form.elements.creneauSouhaite.value.trim();

    if (!objet) {
        showFieldError(form, "objet", "L'objet de la réunion est obligatoire.");
        valid = false;
    } else if (objet.length > 255) {
        showFieldError(form, "objet", "L'objet ne doit pas dépasser 255 caractères.");
        valid = false;
    }

    if (ordreDuJour.length > 4000) {
        showFieldError(form, "ordreDuJour", "L'ordre du jour ne doit pas dépasser 4000 caractères.");
        valid = false;
    }

    if (creneauRaw) {
        const chosen = new Date(creneauRaw);
        if (Number.isNaN(chosen.getTime())) {
            showFieldError(form, "creneauSouhaite", "Le format du créneau souhaité est invalide.");
            valid = false;
        }
    }

    return valid;
}

async function handleReunionSubmit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const submitBtn = document.getElementById("reunion-submit-btn");
    const defaultLabel = "Envoyer la demande";

    clearFormErrors(form);
    if (!validateReunionForm(form)) {
        form.querySelector(".is-invalid")?.focus();
        return;
    }

    const ordreTrimmed = form.elements.ordreDuJour.value.trim();
    const creneauRaw = form.elements.creneauSouhaite.value.trim();
    const payload = {
        objet: form.elements.objet.value.trim(),
        ordreDuJour: ordreTrimmed || null,
        creneauSouhaite: creneauRaw ? (creneauRaw.length === 16 ? `${creneauRaw}:00` : creneauRaw) : null
    };

    setSubmitting(submitBtn, true, defaultLabel, "Envoi en cours…");
    try {
        await post("/api/etudiant/reunions", payload);
        form.reset();
        clearFormErrors(form);
        showToast("Demande de réunion envoyée avec succès.", "success");
        await loadSection("/api/etudiant/stage/reunions", "reunions-body", renderReunions);
    } catch (error) {
        if (error.status === 401) {
            return;
        }
        applyApiFormErrors(form, error);
    } finally {
        setSubmitting(submitBtn, false, defaultLabel);
    }
}

function renderReunions(reunions) {
    const body = document.getElementById("reunions-body");
    const countEl = document.getElementById("reunions-count");
    state.reunions = Array.isArray(reunions) ? reunions : [];
    updatePendingReunionNote();
    countEl.textContent = pluralize(state.reunions.length, "réunion", "réunions");

    if (!state.reunions.length) {
        renderEmptyState(body, "Aucune réunion planifiée ou demandée pour le moment.");
        return;
    }

    const list = el("div", "d-grid gap-3");
    for (const reunion of state.reunions) {
        const card = el("article", "reunion-card");
        const header = el("div", "d-flex flex-wrap justify-content-between align-items-start gap-2 mb-2");
        header.append(el("h3", "h6 fw-bold mb-0", reunion.objet || "Réunion de suivi"));
        header.append(createBadge(STATUT_REUNION_LABELS[reunion.statut], reunion.statut));
        card.append(header);

        const details = el("div", "d-flex flex-wrap gap-3 small text-muted mb-2");
        if (reunion.dateHeure) {
            details.append(el("span", "", `Date : ${formatDateTime(reunion.dateHeure)} (${reunion.dureeMinutes || 30} min)`));
        } else if (reunion.creneauSouhaite) {
            details.append(el("span", "", `Créneau souhaité : ${formatDateTime(reunion.creneauSouhaite)}`));
        }
        if (reunion.dateDemande) {
            details.append(el("span", "", `Demandée le : ${formatDateTime(reunion.dateDemande)}`));
        }
        if (reunion.lieu) {
            details.append(el("span", "", `Lieu : ${reunion.lieu}`));
        }
        const visioUrl = safeWebUrl(reunion.lienVisio);
        if (visioUrl) {
            const link = el("a", "link-success text-decoration-underline", "Lien de visioconférence");
            link.href = visioUrl;
            link.target = "_blank";
            link.rel = "noopener noreferrer";
            details.append(link);
        }
        if (details.childNodes.length) {
            card.append(details);
        }

        if (reunion.ordreDuJour) {
            card.append(el("p", "small mb-2", `Ordre du jour : ${reunion.ordreDuJour}`));
        }
        if (reunion.compteRendu) {
            card.append(el("p", "small mb-0 bg-light border rounded p-2",
                `Compte rendu : ${reunion.compteRendu}`));
        }
        if (reunion.statut === "REFUSEE") {
            const callout = el("div", "reunion-refusal-callout mt-2");
            callout.setAttribute("role", "status");
            callout.append(el("strong", "", "Motif du refus : "));
            callout.append(el("span", "", reunion.motifRefus || "Aucun motif précisé."));
            card.append(callout);
        } else if (reunion.motifRefus) {
            card.append(el("p", "small text-danger fw-semibold mb-0 mt-2",
                `Motif du refus : ${reunion.motifRefus}`));
        }

        list.append(card);
    }

    body.replaceChildren(list);
}

function renderObservations(observations) {
    const body = document.getElementById("observations-body");
    const countEl = document.getElementById("observations-count");
    countEl.textContent = pluralize(observations.length, "message", "messages");

    if (!observations.length) {
        renderEmptyState(body, "Aucune observation ou recommandation de votre encadrant pour le moment.");
        return;
    }

    const list = el("div", "d-grid gap-3");
    for (const obs of observations) {
        const meta = TYPE_OBSERVATION_LABELS[obs.type] || {
            label: obs.type || "Note",
            css: "badge-slate",
            cardClass: ""
        };
        const card = el("article", `observation-card ${meta.cardClass}`.trim());
        const header = el("div", "d-flex flex-wrap justify-content-between align-items-center gap-2 mb-2");
        header.append(createBadge(meta, obs.type));
        const rightMeta = [obs.auteur, formatDateTime(obs.dateCreation)].filter(Boolean).join(" · ");
        if (rightMeta) {
            header.append(el("span", "small text-muted", rightMeta));
        }
        card.append(header);
        card.append(el("p", "mb-0", obs.contenu || ""));
        list.append(card);
    }

    body.replaceChildren(list);
}

// ------------------------------------------------------------------ Chargement principal

async function loadSection(endpoint, bodyId, renderer) {
    const body = document.getElementById(bodyId);
    try {
        const data = await get(endpoint);
        renderer(Array.isArray(data) ? data : []);
    } catch (error) {
        if (error.status === 401) {
            return;
        }
        renderInlineError(body, error, () => loadSection(endpoint, bodyId, renderer));
    }
}

async function loadDashboard() {
    showView("loading");

    const [profilResult, stageResult] = await Promise.allSettled([
        get("/api/etudiant/profil"),
        get("/api/etudiant/stage")
    ]);

    if (profilResult.status === "fulfilled" && profilResult.value) {
        renderProfil(profilResult.value);
    } else if (profilResult.status === "rejected" && profilResult.reason?.status === 401) {
        return;
    }

    if (stageResult.status === "rejected") {
        const error = stageResult.reason;
        if (error?.status === 401) {
            return;
        }
        if (error?.isNotFound) {
            const msgEl = document.getElementById("no-stage-message");
            if (msgEl && error.detail) {
                msgEl.textContent = `${error.detail} Contactez l'administration pédagogique.`;
            }
            showView("no-stage");
            return;
        }
        document.getElementById("global-error-title").textContent = error?.title || "Erreur de chargement";
        document.getElementById("global-error-message").textContent =
            error?.detail || "Impossible de charger les informations de votre stage.";
        showView("error");
        return;
    }

    renderStage(stageResult.value);
    showView("dashboard");

    // Charge d'abord étapes puis livrables/réunions/observations en parallèle
    await Promise.allSettled([
        loadSection("/api/etudiant/stage/etapes", "etapes-body", renderEtapes),
        loadSection("/api/etudiant/livrables", "livrables-body", renderLivrables),
        loadSection("/api/etudiant/stage/reunions", "reunions-body", renderReunions),
        loadSection("/api/etudiant/stage/observations", "observations-body", renderObservations)
    ]);
    // Re-rend les libellés d'étapes sur les livrables une fois les deux réponses arrivées
    if (state.livrables.length > 0 && state.etapes.length > 0) {
        renderLivrables(state.livrables);
    }
}

function wireEvents() {
    document.getElementById("btn-refresh")?.addEventListener("click", loadDashboard);
    document.getElementById("btn-retry-global")?.addEventListener("click", loadDashboard);
    document.getElementById("btn-retry-no-stage")?.addEventListener("click", loadDashboard);

    const logoutBtn = document.getElementById("btn-logout");
    logoutBtn?.addEventListener("click", async () => {
        logoutBtn.disabled = true;
        await logout();
    });

    document.getElementById("livrable-form")?.addEventListener("submit", handleLivrableSubmit);
    document.getElementById("livrable-cancel-btn")?.addEventListener("click", resetLivrableForm);
    document.getElementById("confirm-delete-livrable-btn")?.addEventListener("click", handleConfirmDeleteLivrable);

    document.getElementById("avancement-form")?.addEventListener("submit", handleAvancementSubmit);
    document.getElementById("avancement-livrableId")?.addEventListener("change", updateAvancementHint);

    document.getElementById("reunion-form")?.addEventListener("submit", handleReunionSubmit);

    const navLinks = document.querySelectorAll(".nav-pills .nav-link");
    navLinks.forEach((link) => {
        link.addEventListener("click", () => {
            navLinks.forEach((other) => other.classList.remove("active"));
            link.classList.add("active");
        });
    });
}

wireEvents();
loadDashboard();
