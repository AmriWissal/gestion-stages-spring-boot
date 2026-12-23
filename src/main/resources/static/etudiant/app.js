import { get, logout } from "./api.js";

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
    DEMANDEE: { label: "Demandée", css: "badge-amber" },
    PLANIFIEE: { label: "Planifiée", css: "badge-blue" },
    TENUE: { label: "Tenue", css: "badge-teal" },
    ANNULEE: { label: "Annulée", css: "badge-slate" },
    REFUSEE: { label: "Refusée", css: "badge-rose" }
};

const TYPE_OBSERVATION_LABELS = {
    OBSERVATION: { label: "Observation", css: "badge-blue", cardClass: "is-observation" },
    RECOMMANDATION: { label: "Recommandation", css: "badge-teal", cardClass: "is-recommandation" }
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

function pluralize(count, singular, plural) {
    return `${count} ${count > 1 ? plural : singular}`;
}

function renderEtapes(etapes) {
    const body = document.getElementById("etapes-body");
    const countEl = document.getElementById("etapes-count");
    countEl.textContent = pluralize(etapes.length, "étape", "étapes");

    if (!etapes.length) {
        renderEmptyState(body, "Aucune étape n'est encore définie pour ce stage.");
        return;
    }

    const sorted = [...etapes].sort((a, b) => (a.ordre ?? 0) - (b.ordre ?? 0));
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

        item.append(card);
        timeline.append(item);
    }

    body.replaceChildren(timeline);
}

function renderReunions(reunions) {
    const body = document.getElementById("reunions-body");
    const countEl = document.getElementById("reunions-count");
    countEl.textContent = pluralize(reunions.length, "réunion", "réunions");

    if (!reunions.length) {
        renderEmptyState(body, "Aucune réunion planifiée ou demandée pour le moment.");
        return;
    }

    const list = el("div", "d-grid gap-3");
    for (const reunion of reunions) {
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
        } else if (reunion.dateDemande) {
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
        if (reunion.motifRefus) {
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

    await Promise.allSettled([
        loadSection("/api/etudiant/stage/etapes", "etapes-body", renderEtapes),
        loadSection("/api/etudiant/stage/reunions", "reunions-body", renderReunions),
        loadSection("/api/etudiant/stage/observations", "observations-body", renderObservations)
    ]);
}

function wireEvents() {
    const refreshBtn = document.getElementById("btn-refresh");
    const retryGlobalBtn = document.getElementById("btn-retry-global");
    const retryNoStageBtn = document.getElementById("btn-retry-no-stage");
    const logoutBtn = document.getElementById("btn-logout");

    refreshBtn?.addEventListener("click", loadDashboard);
    retryGlobalBtn?.addEventListener("click", loadDashboard);
    retryNoStageBtn?.addEventListener("click", loadDashboard);
    logoutBtn?.addEventListener("click", async () => {
        logoutBtn.disabled = true;
        await logout();
    });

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
