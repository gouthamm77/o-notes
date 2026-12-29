(() => {
  "use strict";

  const state = {
    user: null,
    authMode: "login",
    notes: [],
    counts: { total: 0, active: 0, done: 0 },
    status: "all",
    query: "",
    editingNoteId: null,
    deletingNoteId: null,
    searchTimer: null,
    loadingNotes: false,
  };

  const els = {
    loadingScreen: document.getElementById("loading-screen"),
    authView: document.getElementById("auth-view"),
    appView: document.getElementById("app-view"),
    authHeading: document.getElementById("auth-heading"),
    authSubtitle: document.getElementById("auth-subtitle"),
    tabLogin: document.getElementById("tab-login"),
    tabRegister: document.getElementById("tab-register"),
    authForm: document.getElementById("auth-form"),
    authError: document.getElementById("auth-error"),
    authUsername: document.getElementById("auth-username"),
    authPassword: document.getElementById("auth-password"),
    usernameHint: document.getElementById("username-hint"),
    passwordHint: document.getElementById("password-hint"),
    togglePassword: document.getElementById("toggle-password"),
    authSubmit: document.getElementById("auth-submit"),
    authThemeToggle: document.getElementById("auth-theme-toggle"),
    themeToggle: document.getElementById("theme-toggle"),
    userBadge: document.getElementById("user-badge"),
    logoutBtn: document.getElementById("logout-btn"),
    notesSummary: document.getElementById("notes-summary"),
    newNoteBtn: document.getElementById("new-note-btn"),
    quickAddForm: document.getElementById("quick-add-form"),
    quickTitle: document.getElementById("quick-title"),
    quickContent: document.getElementById("quick-content"),
    quickExpand: document.getElementById("quick-expand"),
    quickSaveBtn: document.getElementById("quick-save-btn"),
    quickCancelBtn: document.getElementById("quick-cancel-btn"),
    searchInput: document.getElementById("search-input"),
    searchClear: document.getElementById("search-clear"),
    filterPills: Array.from(document.querySelectorAll(".filter-pill")),
    countAll: document.getElementById("count-all"),
    countActive: document.getElementById("count-active"),
    countDone: document.getElementById("count-done"),
    notesGrid: document.getElementById("notes-grid"),
    emptyState: document.getElementById("empty-state"),
    emptyTitle: document.getElementById("empty-title"),
    emptyDescription: document.getElementById("empty-description"),
    emptyCta: document.getElementById("empty-cta"),
    noteModal: document.getElementById("note-modal"),
    noteModalTitle: document.getElementById("note-modal-title"),
    noteModalClose: document.getElementById("note-modal-close"),
    noteForm: document.getElementById("note-form"),
    noteFormError: document.getElementById("note-form-error"),
    noteTitle: document.getElementById("note-title"),
    noteContent: document.getElementById("note-content"),
    noteCharCount: document.getElementById("note-char-count"),
    noteDone: document.getElementById("note-done"),
    noteDeleteFromModal: document.getElementById("note-delete-from-modal"),
    noteCancelBtn: document.getElementById("note-cancel-btn"),
    noteSaveBtn: document.getElementById("note-save-btn"),
    confirmModal: document.getElementById("confirm-modal"),
    confirmMessage: document.getElementById("confirm-message"),
    confirmCancelBtn: document.getElementById("confirm-cancel-btn"),
    confirmDeleteBtn: document.getElementById("confirm-delete-btn"),
    toastContainer: document.getElementById("toast-container"),
  };

  // helpers

  function getCookie(name) {
    const prefix = `${name}=`;
    const parts = document.cookie ? document.cookie.split(";") : [];
    for (const part of parts) {
      const trimmed = part.trim();
      if (trimmed.startsWith(prefix)) {
        return decodeURIComponent(trimmed.slice(prefix.length));
      }
    }
    return null;
  }

  async function api(path, options = {}) {
    const method = (options.method || "GET").toUpperCase();
    const headers = { Accept: "application/json", ...(options.headers || {}) };
    if (options.body !== undefined) {
      headers["Content-Type"] = "application/json";
    }
    if (method !== "GET" && method !== "HEAD" && method !== "OPTIONS") {
      const csrfToken = getCookie("XSRF-TOKEN");
      if (csrfToken) {
        headers["X-XSRF-TOKEN"] = csrfToken;
      }
    }

    const response = await fetch(path, {
      method,
      headers,
      credentials: "same-origin",
      body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
    });

    if (response.status === 204) {
      return null;
    }

    let data = null;
    const text = await response.text();
    if (text) {
      try {
        data = JSON.parse(text);
      } catch {
        data = null;
      }
    }

    if (!response.ok) {
      const error = new Error(data?.message || "Something went wrong. Please try again.");
      error.status = response.status;
      error.fieldErrors = data?.fieldErrors || {};
      throw error;
    }

    return data;
  }

  function showToast(message, type = "info") {
    const toast = document.createElement("div");
    toast.className = `toast${type === "error" ? " error" : ""}`;
    toast.textContent = message;
    els.toastContainer.appendChild(toast);
    window.setTimeout(() => {
      toast.style.opacity = "0";
      toast.style.transition = "opacity 0.2s ease";
      window.setTimeout(() => toast.remove(), 220);
    }, 2600);
  }

  function formatRelativeTime(isoString) {
    if (!isoString) return "";
    const date = new Date(isoString);
    const diffSeconds = Math.floor((Date.now() - date.getTime()) / 1000);
    if (diffSeconds < 45) return "Just now";
    const diffMinutes = Math.floor(diffSeconds / 60);
    if (diffMinutes < 60) return `${diffMinutes}m ago`;
    const diffHours = Math.floor(diffMinutes / 60);
    if (diffHours < 24) return `${diffHours}h ago`;
    const diffDays = Math.floor(diffHours / 24);
    if (diffDays < 7) return `${diffDays}d ago`;
    return date.toLocaleDateString(undefined, { month: "short", day: "numeric" });
  }

  function toggleTheme() {
    const current = document.documentElement.getAttribute("data-theme") === "dark" ? "dark" : "light";
    const next = current === "dark" ? "light" : "dark";
    document.documentElement.setAttribute("data-theme", next);
    try {
      localStorage.setItem("onotes-theme", next);
    } catch {}
  }

  function createSvg(paths, viewBox = "0 0 24 24", strokeWidth = 2) {
    const ns = "http://www.w3.org/2000/svg";
    const svg = document.createElementNS(ns, "svg");
    svg.setAttribute("viewBox", viewBox);
    svg.setAttribute("fill", "none");
    svg.setAttribute("stroke", "currentColor");
    svg.setAttribute("stroke-width", String(strokeWidth));
    svg.setAttribute("stroke-linecap", "round");
    svg.setAttribute("stroke-linejoin", "round");
    for (const def of paths) {
      const el = document.createElementNS(ns, def.tag);
      for (const [k, v] of Object.entries(def.attrs)) {
        el.setAttribute(k, v);
      }
      svg.appendChild(el);
    }
    return svg;
  }

  // view switching

  function showAuthView() {
    state.user = null;
    state.notes = [];
    els.loadingScreen.hidden = true;
    els.appView.hidden = true;
    els.authView.hidden = false;
    closeNoteModal();
    closeConfirmModal();
    els.authError.hidden = true;
    els.authUsername.focus();
  }

  function showAppView(user) {
    state.user = user;
    els.userBadge.textContent = user.username;
    els.loadingScreen.hidden = true;
    els.authView.hidden = true;
    els.appView.hidden = false;
    loadNotes();
  }

  function setAuthMode(mode) {
    state.authMode = mode;
    const isRegister = mode === "register";
    els.tabLogin.classList.toggle("active", !isRegister);
    els.tabLogin.setAttribute("aria-selected", String(!isRegister));
    els.tabRegister.classList.toggle("active", isRegister);
    els.tabRegister.setAttribute("aria-selected", String(isRegister));

    els.authHeading.textContent = isRegister ? "Create your account" : "Welcome back";
    els.authSubtitle.textContent = isRegister
      ? "Keep your private notes synced across every device."
      : "Your private notes, ready on any phone or laptop.";
    els.authSubmit.textContent = isRegister ? "Create account" : "Log in";
    els.authPassword.setAttribute("autocomplete", isRegister ? "new-password" : "current-password");
    els.authPassword.placeholder = isRegister ? "At least 8 characters" : "Enter your password";
    els.usernameHint.hidden = !isRegister;
    els.passwordHint.hidden = !isRegister;
    els.authError.hidden = true;
  }

  // auth handlers

  async function handleAuthSubmit(event) {
    event.preventDefault();
    els.authError.hidden = true;

    const username = els.authUsername.value.trim();
    const password = els.authPassword.value;

    if (!username || !password) {
      els.authError.textContent = "Please enter both a username and password.";
      els.authError.hidden = false;
      return;
    }

    if (state.authMode === "register" && password.length < 8) {
      els.authError.textContent = "Password must be at least 8 characters long.";
      els.authError.hidden = false;
      return;
    }

    const originalLabel = els.authSubmit.textContent;
    els.authSubmit.disabled = true;
    els.authSubmit.textContent = state.authMode === "register" ? "Creating account…" : "Logging in…";

    try {
      const endpoint = state.authMode === "register" ? "/api/auth/register" : "/api/auth/login";
      const user = await api(endpoint, { method: "POST", body: { username, password } });
      els.authForm.reset();
      showToast(state.authMode === "register" ? `Welcome, ${user.username}!` : `Signed in as ${user.username}`);
      showAppView(user);
    } catch (error) {
      els.authError.textContent = error.message;
      els.authError.hidden = false;
    } finally {
      els.authSubmit.disabled = false;
      els.authSubmit.textContent = originalLabel;
    }
  }

  async function handleLogout() {
    try {
      await api("/api/auth/logout", { method: "POST" });
    } catch {
      // session may already be gone, still send user back to login
    }
    try {
      // grab a fresh CSRF cookie right away in case they log back in without refreshing
      await api("/api/auth/me");
    } catch {
      // ignore if offline
    }
    state.query = "";
    state.status = "all";
    els.searchInput.value = "";
    els.searchClear.hidden = true;
    updateFilterUI();
    showToast("Logged out");
    showAuthView();
  }

  // loading and rendering notes

  async function loadNotes() {
    if (!state.user) return;
    state.loadingNotes = true;
    try {
      const params = new URLSearchParams();
      if (state.query) params.set("q", state.query);
      params.set("status", state.status);
      const data = await api(`/api/notes?${params.toString()}`);
      state.notes = data.notes || [];
      state.counts = {
        total: data.totalCount || 0,
        active: data.activeCount || 0,
        done: data.doneCount || 0,
      };
      renderCounts();
      renderNotes();
    } catch (error) {
      if (error.status === 401) {
        showAuthView();
        showToast("Your session expired. Please log in again.", "error");
        return;
      }
      showToast(error.message, "error");
    } finally {
      state.loadingNotes = false;
    }
  }

  function renderCounts() {
    const { total, active, done } = state.counts;
    els.countAll.textContent = String(total);
    els.countActive.textContent = String(active);
    els.countDone.textContent = String(done);

    if (total === 0) {
      els.notesSummary.textContent = "Private workspace synced to PostgreSQL";
    } else {
      const activeText = `${active} active`;
      const doneText = `${done} done`;
      els.notesSummary.textContent = `${activeText} · ${doneText}`;
    }
  }

  function updateFilterUI() {
    for (const pill of els.filterPills) {
      const active = pill.dataset.status === state.status;
      pill.classList.toggle("active", active);
      pill.setAttribute("aria-selected", String(active));
    }
  }

  function renderNotes() {
    els.notesGrid.innerHTML = "";

    if (state.notes.length === 0) {
      els.emptyState.hidden = false;
      if (state.query) {
        els.emptyTitle.textContent = "No matching notes";
        els.emptyDescription.textContent = `Nothing matched “${state.query}”. Try a different search term.`;
        els.emptyCta.textContent = "Clear search";
      } else if (state.status === "done") {
        els.emptyTitle.textContent = "No completed notes yet";
        els.emptyDescription.textContent = "Mark a note as done and it will show up here.";
        els.emptyCta.textContent = "Show all notes";
      } else if (state.status === "active") {
        els.emptyTitle.textContent = "All caught up";
        els.emptyDescription.textContent = "You have no active notes right now.";
        els.emptyCta.textContent = "New note";
      } else {
        els.emptyTitle.textContent = "No notes yet";
        els.emptyDescription.textContent = "Capture your first thought above, or tap “New note” to get started.";
        els.emptyCta.textContent = "Create your first note";
      }
      return;
    }

    els.emptyState.hidden = true;
    const fragment = document.createDocumentFragment();

    for (const note of state.notes) {
      const card = document.createElement("article");
      card.className = `note-card${note.done ? " done" : ""}`;
      card.tabIndex = 0;
      card.setAttribute("role", "button");
      card.setAttribute("aria-label", `Edit note: ${note.title}`);
      card.addEventListener("click", () => openEditModal(note));
      card.addEventListener("keydown", (e) => {
        if (e.target === card && (e.key === "Enter" || e.key === " ")) {
          e.preventDefault();
          openEditModal(note);
        }
      });

      const top = document.createElement("div");
      top.className = "note-card-top";

      const checkBtn = document.createElement("button");
      checkBtn.type = "button";
      checkBtn.className = "done-toggle";
      checkBtn.setAttribute("aria-label", note.done ? "Mark as active" : "Mark as done");
      checkBtn.title = note.done ? "Mark as active" : "Mark as done";
      checkBtn.appendChild(createSvg([{ tag: "polyline", attrs: { points: "20 6 9 17 4 12" } }], "0 0 24 24", 2.8));
      checkBtn.addEventListener("click", (e) => {
        e.stopPropagation();
        toggleNoteDone(note);
      });

      const title = document.createElement("h3");
      title.className = "note-title";
      title.textContent = note.title;

      top.append(checkBtn, title);
      card.appendChild(top);

      if (note.content) {
        const content = document.createElement("p");
        content.className = "note-content";
        content.textContent = note.content;
        card.appendChild(content);
      }

      const footer = document.createElement("div");
      footer.className = "note-footer";

      const meta = document.createElement("span");
      meta.className = "note-meta";
      if (note.done) {
        const badge = document.createElement("span");
        badge.className = "done-badge";
        badge.textContent = "Done";
        meta.appendChild(badge);
      }
      const time = document.createElement("span");
      time.textContent = formatRelativeTime(note.updatedAt || note.createdAt);
      meta.appendChild(time);

      const actions = document.createElement("div");
      actions.className = "note-actions";

      const editBtn = document.createElement("button");
      editBtn.type = "button";
      editBtn.className = "note-action-btn";
      editBtn.setAttribute("aria-label", "Edit note");
      editBtn.title = "Edit";
      editBtn.appendChild(
        createSvg([
          { tag: "path", attrs: { d: "M12 20h9" } },
          { tag: "path", attrs: { d: "M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z" } },
        ])
      );
      editBtn.addEventListener("click", (e) => {
        e.stopPropagation();
        openEditModal(note);
      });

      const deleteBtn = document.createElement("button");
      deleteBtn.type = "button";
      deleteBtn.className = "note-action-btn delete";
      deleteBtn.setAttribute("aria-label", "Delete note");
      deleteBtn.title = "Delete";
      deleteBtn.appendChild(
        createSvg([
          { tag: "polyline", attrs: { points: "3 6 5 6 21 6" } },
          { tag: "path", attrs: { d: "M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6" } },
          { tag: "path", attrs: { d: "M10 11v6M14 11v6" } },
          { tag: "path", attrs: { d: "M9 6V4a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2" } },
        ])
      );
      deleteBtn.addEventListener("click", (e) => {
        e.stopPropagation();
        openConfirmDelete(note);
      });

      actions.append(editBtn, deleteBtn);
      footer.append(meta, actions);
      card.appendChild(footer);
      fragment.appendChild(card);
    }

    els.notesGrid.appendChild(fragment);
  }

  // create / edit / delete notes

  async function toggleNoteDone(note) {
    try {
      await api(`/api/notes/${note.id}`, {
        method: "PATCH",
        body: { done: !note.done },
      });
      showToast(note.done ? "Marked as active" : "Marked as done");
      await loadNotes();
    } catch (error) {
      if (error.status === 401) return showAuthView();
      showToast(error.message, "error");
    }
  }

  function collapseQuickAdd() {
    els.quickAddForm.reset();
    els.quickExpand.hidden = true;
    els.quickSaveBtn.hidden = true;
  }

  async function handleQuickAdd(event) {
    event.preventDefault();
    const title = els.quickTitle.value.trim();
    const content = els.quickContent.value.trim();
    if (!title) {
      els.quickTitle.focus();
      return;
    }

    els.quickSaveBtn.disabled = true;
    try {
      await api("/api/notes", {
        method: "POST",
        body: { title, content, done: false },
      });
      collapseQuickAdd();
      showToast("Note added");
      await loadNotes();
    } catch (error) {
      if (error.status === 401) return showAuthView();
      showToast(error.message, "error");
    } finally {
      els.quickSaveBtn.disabled = false;
    }
  }

  function updateCharCount() {
    const len = els.noteContent.value.length;
    els.noteCharCount.textContent = `${len.toLocaleString()} / 10,000`;
  }

  function openCreateModal() {
    state.editingNoteId = null;
    els.noteModalTitle.textContent = "New note";
    els.noteSaveBtn.textContent = "Save note";
    els.noteTitle.value = "";
    els.noteContent.value = "";
    els.noteDone.checked = false;
    els.noteDeleteFromModal.hidden = true;
    els.noteFormError.hidden = true;
    updateCharCount();
    els.noteModal.hidden = false;
    els.noteTitle.focus();
  }

  function openEditModal(note) {
    state.editingNoteId = note.id;
    els.noteModalTitle.textContent = "Edit note";
    els.noteSaveBtn.textContent = "Save changes";
    els.noteTitle.value = note.title;
    els.noteContent.value = note.content || "";
    els.noteDone.checked = Boolean(note.done);
    els.noteDeleteFromModal.hidden = false;
    els.noteFormError.hidden = true;
    updateCharCount();
    els.noteModal.hidden = false;
    els.noteTitle.focus();
  }

  function closeNoteModal() {
    els.noteModal.hidden = true;
    state.editingNoteId = null;
  }

  async function handleNoteSubmit(event) {
    event.preventDefault();
    els.noteFormError.hidden = true;

    const title = els.noteTitle.value.trim();
    const content = els.noteContent.value.trim();
    const done = els.noteDone.checked;

    if (!title) {
      els.noteFormError.textContent = "Please enter a title for your note.";
      els.noteFormError.hidden = false;
      els.noteTitle.focus();
      return;
    }

    els.noteSaveBtn.disabled = true;
    try {
      if (state.editingNoteId === null) {
        await api("/api/notes", {
          method: "POST",
          body: { title, content, done },
        });
        showToast("Note created");
      } else {
        await api(`/api/notes/${state.editingNoteId}`, {
          method: "PUT",
          body: { title, content, done },
        });
        showToast("Note updated");
      }
      closeNoteModal();
      await loadNotes();
    } catch (error) {
      if (error.status === 401) {
        closeNoteModal();
        showAuthView();
        return;
      }
      els.noteFormError.textContent = error.message;
      els.noteFormError.hidden = false;
    } finally {
      els.noteSaveBtn.disabled = false;
    }
  }

  function openConfirmDelete(note) {
    state.deletingNoteId = note.id;
    els.confirmMessage.textContent = `“${note.title}” will be permanently deleted from your account.`;
    els.confirmModal.hidden = false;
    els.confirmDeleteBtn.focus();
  }

  function closeConfirmModal() {
    els.confirmModal.hidden = true;
    state.deletingNoteId = null;
  }

  async function handleConfirmDelete() {
    if (state.deletingNoteId === null) return;
    const noteId = state.deletingNoteId;
    els.confirmDeleteBtn.disabled = true;
    try {
      await api(`/api/notes/${noteId}`, { method: "DELETE" });
      closeConfirmModal();
      if (state.editingNoteId === noteId) {
        closeNoteModal();
      }
      showToast("Note deleted");
      await loadNotes();
    } catch (error) {
      if (error.status === 401) {
        closeConfirmModal();
        showAuthView();
        return;
      }
      showToast(error.message, "error");
    } finally {
      els.confirmDeleteBtn.disabled = false;
    }
  }

  // event listeners

  function bindEvents() {
    els.authThemeToggle.addEventListener("click", toggleTheme);
    els.themeToggle.addEventListener("click", toggleTheme);

    els.tabLogin.addEventListener("click", () => setAuthMode("login"));
    els.tabRegister.addEventListener("click", () => setAuthMode("register"));
    els.authForm.addEventListener("submit", handleAuthSubmit);

    els.togglePassword.addEventListener("click", () => {
      const showing = els.authPassword.type === "text";
      els.authPassword.type = showing ? "password" : "text";
      els.togglePassword.classList.toggle("showing", !showing);
      els.togglePassword.setAttribute("aria-label", showing ? "Show password" : "Hide password");
    });

    els.logoutBtn.addEventListener("click", handleLogout);
    els.newNoteBtn.addEventListener("click", openCreateModal);

    // quick add box
    els.quickTitle.addEventListener("focus", () => {
      els.quickExpand.hidden = false;
      els.quickSaveBtn.hidden = true;
    });
    els.quickCancelBtn.addEventListener("click", collapseQuickAdd);
    els.quickAddForm.addEventListener("submit", handleQuickAdd);
    els.quickContent.addEventListener("keydown", (e) => {
      if ((e.ctrlKey || e.metaKey) && e.key === "Enter") {
        e.preventDefault();
        els.quickAddForm.requestSubmit();
      }
    });

    // wait a bit before hitting the search endpoint
    els.searchInput.addEventListener("input", () => {
      const value = els.searchInput.value.trim();
      els.searchClear.hidden = value.length === 0;
      window.clearTimeout(state.searchTimer);
      state.searchTimer = window.setTimeout(() => {
        state.query = value;
        loadNotes();
      }, 200);
    });

    els.searchClear.addEventListener("click", () => {
      els.searchInput.value = "";
      els.searchClear.hidden = true;
      state.query = "";
      els.searchInput.focus();
      loadNotes();
    });

    // Filter pills
    for (const pill of els.filterPills) {
      pill.addEventListener("click", () => {
        state.status = pill.dataset.status;
        updateFilterUI();
        loadNotes();
      });
    }

    // Empty state CTA
    els.emptyCta.addEventListener("click", () => {
      if (state.query) {
        els.searchInput.value = "";
        els.searchClear.hidden = true;
        state.query = "";
        loadNotes();
      } else if (state.status === "done") {
        state.status = "all";
        updateFilterUI();
        loadNotes();
      } else {
        openCreateModal();
      }
    });

    // Note modal
    els.noteModalClose.addEventListener("click", closeNoteModal);
    els.noteCancelBtn.addEventListener("click", closeNoteModal);
    els.noteForm.addEventListener("submit", handleNoteSubmit);
    els.noteContent.addEventListener("input", updateCharCount);
    els.noteContent.addEventListener("keydown", (e) => {
      if ((e.ctrlKey || e.metaKey) && e.key === "Enter") {
        e.preventDefault();
        els.noteForm.requestSubmit();
      }
    });
    els.noteDeleteFromModal.addEventListener("click", () => {
      const note = state.notes.find((n) => n.id === state.editingNoteId);
      if (note) openConfirmDelete(note);
    });
    els.noteModal.addEventListener("click", (e) => {
      if (e.target === els.noteModal) closeNoteModal();
    });

    // Confirm modal
    els.confirmCancelBtn.addEventListener("click", closeConfirmModal);
    els.confirmDeleteBtn.addEventListener("click", handleConfirmDelete);
    els.confirmModal.addEventListener("click", (e) => {
      if (e.target === els.confirmModal) closeConfirmModal();
    });

    // Keyboard shortcuts
    document.addEventListener("keydown", (e) => {
      if (e.key === "Escape") {
        if (!els.confirmModal.hidden) {
          closeConfirmModal();
        } else if (!els.noteModal.hidden) {
          closeNoteModal();
        }
        return;
      }

      if (els.appView.hidden || !els.noteModal.hidden || !els.confirmModal.hidden) return;
      const tag = document.activeElement?.tagName;
      if (tag === "INPUT" || tag === "TEXTAREA") return;

      if (e.key === "/") {
        e.preventDefault();
        els.searchInput.focus();
      } else if (e.key.toLowerCase() === "n" && !e.ctrlKey && !e.metaKey && !e.altKey) {
        e.preventDefault();
        openCreateModal();
      }
    });
  }

  // start the app

  async function init() {
    bindEvents();
    try {
      const session = await api("/api/auth/me");
      if (session?.authenticated && session.user) {
        showAppView(session.user);
      } else {
        showAuthView();
      }
    } catch {
      showAuthView();
      showToast("Unable to reach server. Please refresh.", "error");
    }
  }

  init();
})();
