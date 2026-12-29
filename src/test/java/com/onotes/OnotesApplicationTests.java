package com.onotes;

import com.onotes.model.AppUser;
import com.onotes.repository.AppUserRepository;
import com.onotes.repository.NoteRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OnotesApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private NoteRepository noteRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDb() {
        noteRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void registersUserWithBcryptHashAndCreatesSession() throws Exception {
        Cookie csrf = fetchCsrfCookie();

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .cookie(csrf)
                        .header("X-XSRF-TOKEN", csrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"Alice_1","password":"StrongPassword123"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username", is("alice_1")))
                .andReturn();

        AppUser saved = userRepository.findByUsernameIgnoreCase("alice_1").orElseThrow();
        assertThat(saved.getPasswordHash()).isNotEqualTo("StrongPassword123");
        assertThat(saved.getPasswordHash()).startsWith("$2");
        assertThat(passwordEncoder.matches("StrongPassword123", saved.getPasswordHash())).isTrue();

        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated", is(true)))
                .andExpect(jsonPath("$.user.username", is("alice_1")));
    }

    @Test
    void rejectsDuplicateUsernameCaseInsensitively() throws Exception {
        register("bob_user", "Password123!");
        Cookie csrf = fetchCsrfCookie();

        mockMvc.perform(post("/api/auth/register")
                        .cookie(csrf)
                        .header("X-XSRF-TOKEN", csrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"BOB_USER","password":"AnotherPassword123!"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already taken")));
    }

    @Test
    void loginRejectsWrongPasswordSucceedsWithValidCredentialsAndLogoutClearsSession() throws Exception {
        register("charlie", "CorrectHorse1!");
        Cookie csrf = fetchCsrfCookie();

        mockMvc.perform(post("/api/auth/login")
                        .cookie(csrf)
                        .header("X-XSRF-TOKEN", csrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"charlie","password":"WrongPassword1!"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Invalid username or password.")));

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .cookie(csrf)
                        .header("X-XSRF-TOKEN", csrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"Charlie","password":"CorrectHorse1!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username", is("charlie")))
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mockMvc.perform(post("/api/auth/logout")
                        .session(session)
                        .cookie(csrf)
                        .header("X-XSRF-TOKEN", csrf.getValue()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/notes").session(session))
                .andExpect(status().isUnauthorized());

        // Re-fetching /api/auth/me after logout provides a valid CSRF cookie for logging back in.
        Cookie freshCsrf = fetchCsrfCookie();
        mockMvc.perform(post("/api/auth/login")
                        .cookie(freshCsrf)
                        .header("X-XSRF-TOKEN", freshCsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"charlie","password":"CorrectHorse1!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username", is("charlie")));
    }

    @Test
    void fullNoteLifecycleSearchFilterAndCsrfEnforcement() throws Exception {
        ClientSession alice = register("alice", "AlicePass123!");

        // Missing CSRF token should be blocked with 403
        mockMvc.perform(post("/api/notes")
                        .session(alice.session())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Blocked","content":"No CSRF"}
                                """))
                .andExpect(status().isForbidden());

        // Create two notes
        MvcResult groceriesResult = mockMvc.perform(post("/api/notes")
                        .session(alice.session())
                        .cookie(alice.csrf())
                        .header("X-XSRF-TOKEN", alice.csrf().getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Grocery list","content":"Milk, eggs, coffee"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.done", is(false)))
                .andReturn();

        long groceriesId = extractId(groceriesResult.getResponse().getContentAsString());

        mockMvc.perform(post("/api/notes")
                        .session(alice.session())
                        .cookie(alice.csrf())
                        .header("X-XSRF-TOKEN", alice.csrf().getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Spring Boot deploy","content":"Push to GitHub and configure Neon Postgres"}
                                """))
                .andExpect(status().isCreated());

        // Edit note
        mockMvc.perform(put("/api/notes/" + groceriesId)
                        .session(alice.session())
                        .cookie(alice.csrf())
                        .header("X-XSRF-TOKEN", alice.csrf().getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Weekly groceries","content":"Milk, eggs, espresso beans","done":false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Weekly groceries")));

        // Mark done via PATCH
        mockMvc.perform(patch("/api/notes/" + groceriesId)
                        .session(alice.session())
                        .cookie(alice.csrf())
                        .header("X-XSRF-TOKEN", alice.csrf().getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"done":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.done", is(true)));

        // Counts and filtering
        mockMvc.perform(get("/api/notes").param("status", "done").session(alice.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notes", hasSize(1)))
                .andExpect(jsonPath("$.totalCount", is(2)))
                .andExpect(jsonPath("$.activeCount", is(1)))
                .andExpect(jsonPath("$.doneCount", is(1)));

        // Search across content (case-insensitive)
        mockMvc.perform(get("/api/notes").param("q", "ESPRESSO").session(alice.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notes", hasSize(1)))
                .andExpect(jsonPath("$.notes[0].title", is("Weekly groceries")));

        // Delete note
        mockMvc.perform(delete("/api/notes/" + groceriesId)
                        .session(alice.session())
                        .cookie(alice.csrf())
                        .header("X-XSRF-TOKEN", alice.csrf().getValue()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/notes").session(alice.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount", is(1)));
    }

    @Test
    void usersCannotAccessModifyOrDeleteOtherUsersNotes() throws Exception {
        ClientSession alice = register("alice", "AlicePass123!");
        ClientSession bob = register("bob", "BobPassword123!");

        MvcResult created = mockMvc.perform(post("/api/notes")
                        .session(alice.session())
                        .cookie(alice.csrf())
                        .header("X-XSRF-TOKEN", alice.csrf().getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Alice secret","content":"Private thoughts"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        long aliceNoteId = extractId(created.getResponse().getContentAsString());

        // Bob sees zero notes
        mockMvc.perform(get("/api/notes").session(bob.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notes", hasSize(0)))
                .andExpect(jsonPath("$.totalCount", is(0)));

        // Bob cannot read, update, patch, or delete Alice's note
        mockMvc.perform(get("/api/notes/" + aliceNoteId).session(bob.session()))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/notes/" + aliceNoteId)
                        .session(bob.session())
                        .cookie(bob.csrf())
                        .header("X-XSRF-TOKEN", bob.csrf().getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Hacked","content":"Nope","done":true}
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/notes/" + aliceNoteId)
                        .session(bob.session())
                        .cookie(bob.csrf())
                        .header("X-XSRF-TOKEN", bob.csrf().getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"done":true}
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/notes/" + aliceNoteId)
                        .session(bob.session())
                        .cookie(bob.csrf())
                        .header("X-XSRF-TOKEN", bob.csrf().getValue()))
                .andExpect(status().isNotFound());

        // Alice's note is intact
        mockMvc.perform(get("/api/notes/" + aliceNoteId).session(alice.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Alice secret")))
                .andExpect(jsonPath("$.done", is(false)));
    }

    @Test
    void unauthenticatedRequestsToNotesReturnUnauthorizedAndStaticIndexIsPublic() throws Exception {
        mockMvc.perform(get("/api/notes"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated", is(false)));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk());
    }

    private Cookie fetchCsrfCookie() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andReturn();
        Cookie csrf = result.getResponse().getCookie("XSRF-TOKEN");
        assertThat(csrf).isNotNull();
        assertThat(csrf.getValue()).isNotBlank();
        return csrf;
    }

    private ClientSession register(String username, String password) throws Exception {
        Cookie csrf = fetchCsrfCookie();
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .cookie(csrf)
                        .header("X-XSRF-TOKEN", csrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session).isNotNull();
        return new ClientSession(session, csrf);
    }

    private long extractId(String json) {
        int start = json.indexOf("\"id\":") + 5;
        int end = start;
        while (end < json.length() && Character.isDigit(json.charAt(end))) {
            end++;
        }
        return Long.parseLong(json.substring(start, end));
    }

    private record ClientSession(MockHttpSession session, Cookie csrf) {
    }
}
