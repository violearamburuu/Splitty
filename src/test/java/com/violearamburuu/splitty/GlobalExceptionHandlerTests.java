package com.violearamburuu.splitty;

import com.violearamburuu.splitty.controller.AuthController;
import com.violearamburuu.splitty.exception.ConflictException;
import com.violearamburuu.splitty.exception.GlobalExceptionHandler;
import com.violearamburuu.splitty.exception.NotFoundException;
import com.violearamburuu.splitty.model.User;
import com.violearamburuu.splitty.security.JwtUtil;
import com.violearamburuu.splitty.services.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTests {

    private static final String LOGIN_BODY = """
            { "email": "ana@test.com", "password": "wrong" }
            """;
    private static final String REGISTER_BODY = """
            { "name": "Ana", "email": "ana@test.com", "password": "rawpass1" }
            """;

    @Mock private UserService userService;
    @Mock private JwtUtil jwtUtil;
    @Mock private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        // runs only AuthController and the handler: no database, no Spring Security
        mockMvc = MockMvcBuilders
                .standaloneSetup(new AuthController(userService, jwtUtil, passwordEncoder))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private ResultActions postJson(String url, String body) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void login_unknownEmail_returns401WithoutRevealingIt() throws Exception {
        when(userService.findUserByEmail("ana@test.com"))
                .thenThrow(new NotFoundException("User not found: ana@test.com"));

        postJson("/auth/login", LOGIN_BODY)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Invalid credentials"));
    }

    @Test
    void login_wrongPassword_returns401() throws Exception {
        when(userService.findUserByEmail("ana@test.com"))
                .thenReturn(new User("Ana", "ana@test.com", "hash"));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

        postJson("/auth/login", LOGIN_BODY)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Invalid credentials"));
    }

    @Test
    void register_duplicateEmail_returns409() throws Exception {
        when(userService.createUser(any(), any(), any()))
                .thenThrow(new ConflictException("Email already in use: ana@test.com"));

        postJson("/auth/register", REGISTER_BODY)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Email already in use: ana@test.com"));
    }

    @Test
    void unexpectedError_returns500WithoutLeakingDetails() throws Exception {
        when(userService.createUser(any(), any(), any()))
                .thenThrow(new RuntimeException("secret database detail"));

        postJson("/auth/register", REGISTER_BODY)
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Something went wrong"));
    }

    @Test
    void register_invalidEmail_returns400WithoutCreatingUser() throws Exception {
        postJson("/auth/register", """
                { "name": "Ana", "email": "not-an-email", "password": "rawpass1" }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verify(userService, never()).createUser(any(), any(), any());
    }

    @Test
    void malformedJson_returns400() throws Exception {
        postJson("/auth/login", "{bad")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
