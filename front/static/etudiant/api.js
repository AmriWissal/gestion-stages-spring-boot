/**
 * Client REST réutilisable pour l'espace étudiant (CSR).
 * Gère les cookies de session, la protection CSRF (XSRF-TOKEN / X-XSRF-TOKEN),
 * l'expiration de session et les erreurs RFC 9457 (ProblemDetail).
 */

const UNSAFE_METHODS = new Set(["POST", "PUT", "PATCH", "DELETE"]);

const DEFAULT_ERROR_MESSAGES = {
    400: "La requête contient des données invalides.",
    401: "Votre session a expiré. Veuillez vous reconnecter.",
    403: "Vous n'avez pas l'autorisation d'effectuer cette action.",
    404: "La ressource demandée est introuvable.",
    409: "Cette action entre en conflit avec l'état actuel des données.",
    500: "Une erreur interne est survenue sur le serveur. Veuillez réessayer."
};

export class ApiError extends Error {
    constructor({
        status = 0,
        title = "Erreur",
        detail = "Une erreur est survenue.",
        errors = null,
        isNetworkError = false
    } = {}) {
        super(detail);
        this.name = "ApiError";
        this.status = status;
        this.title = title;
        this.detail = detail;
        this.errors = errors;
        this.isNetworkError = isNetworkError;
        this.isNotFound = status === 404;
    }
}

export function getCsrfToken() {
    const match = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
    return match ? decodeURIComponent(match[1]) : "";
}

function redirectToLoginExpired() {
    if (!window.location.pathname.startsWith("/login")) {
        window.location.assign("/login?expired");
    }
}

function isLoginRedirectResponse(response, path) {
    if (response.status === 401) {
        return true;
    }
    if (response.redirected) {
        try {
            const redirectedUrl = new URL(response.url, window.location.origin);
            if (redirectedUrl.pathname.startsWith("/login")) {
                return true;
            }
        } catch {
            // URL invalide ignorée
        }
    }
    const contentType = response.headers.get("content-type") || "";
    return path.startsWith("/api/") && contentType.includes("text/html");
}

async function parseErrorResponse(response) {
    const contentType = response.headers.get("content-type") || "";
    const fallbackDetail = DEFAULT_ERROR_MESSAGES[response.status]
        || `Erreur HTTP ${response.status}. Veuillez réessayer.`;

    if (contentType.includes("application/problem+json") || contentType.includes("application/json")) {
        try {
            const payload = await response.json();
            return new ApiError({
                status: payload.status || response.status,
                title: payload.title || "Erreur",
                detail: payload.detail || fallbackDetail,
                errors: payload.errors || null
            });
        } catch {
            // Corps JSON vide ou illisible : repli ci-dessous
        }
    }

    return new ApiError({
        status: response.status,
        title: `Erreur ${response.status}`,
        detail: fallbackDetail
    });
}

async function request(method, path, body) {
    const upperMethod = method.toUpperCase();
    const headers = {
        Accept: "application/json, application/problem+json"
    };

    if (UNSAFE_METHODS.has(upperMethod)) {
        const csrfToken = getCsrfToken();
        if (csrfToken) {
            headers["X-XSRF-TOKEN"] = csrfToken;
        }
    }

    const options = {
        method: upperMethod,
        credentials: "same-origin",
        headers
    };

    if (body !== undefined && body !== null) {
        headers["Content-Type"] = "application/json";
        options.body = JSON.stringify(body);
    }

    let response;
    try {
        response = await fetch(path, options);
    } catch {
        throw new ApiError({
            status: 0,
            title: "Erreur réseau",
            detail: "Impossible de joindre le serveur. Vérifiez votre connexion et réessayez.",
            isNetworkError: true
        });
    }

    if (isLoginRedirectResponse(response, path)) {
        redirectToLoginExpired();
        throw new ApiError({
            status: 401,
            title: "Session expirée",
            detail: DEFAULT_ERROR_MESSAGES[401]
        });
    }

    if (!response.ok) {
        throw await parseErrorResponse(response);
    }

    if (response.status === 204) {
        return null;
    }

    const contentType = response.headers.get("content-type") || "";
    if (!contentType.includes("application/json")) {
        return null;
    }
    return response.json();
}

export function get(path) {
    return request("GET", path);
}

export function post(path, body) {
    return request("POST", path, body);
}

export function put(path, body) {
    return request("PUT", path, body);
}

export function del(path) {
    return request("DELETE", path);
}

/**
 * Déconnecte l'utilisateur via POST /logout en transmettant l'en-tête X-XSRF-TOKEN
 * afin de respecter SpaCsrfTokenRequestHandler (jeton brut issu du cookie XSRF-TOKEN).
 */
export async function logout() {
    const headers = {};
    const csrfToken = getCsrfToken();
    if (csrfToken) {
        headers["X-XSRF-TOKEN"] = csrfToken;
    }
    try {
        await fetch("/logout", {
            method: "POST",
            credentials: "same-origin",
            headers
        });
    } finally {
        window.location.assign("/login?logout");
    }
}
