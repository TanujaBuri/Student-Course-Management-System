package scms.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import scms.entity.Role;
import scms.entity.Student;
import scms.entity.User;
import scms.repository.StudentRepository;
import scms.repository.UserRepository;
import scms.service.JwtService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private Student aliceStudent;
    private Student bobStudent;
    private String aliceToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        String encoded = passwordEncoder.encode("password123");

        User alice = userRepository.save(
                new User("test_alice@example.com", encoded, Role.STUDENT));
        User bob = userRepository.save(
                new User("test_bob@example.com", encoded, Role.STUDENT));
        User admin = userRepository.save(
                new User("test_admin@example.com", encoded, Role.ADMIN));

        aliceStudent = studentRepository.save(
                new Student(alice, "Test Alice", "CS", 2));
        bobStudent = studentRepository.save(
                new Student(bob, "Test Bob", "Math", 1));

        aliceToken = jwtService.generateToken(alice);
        adminToken = jwtService.generateToken(admin);
    }

    @Test
    void getCourses_PublicEndpoint_Returns200() throws Exception {
        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk());
    }

    @Test
    void getStudent_WithoutToken_Returns401() throws Exception {
        mockMvc.perform(get("/api/students/" + aliceStudent.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createCourse_WithStudentToken_Returns403() throws Exception {
        String courseJson = """
                {
                    "courseCode": "TST101",
                    "courseName": "Test Course",
                    "credits": 3,
                    "capacity": 20
                }
                """;

        mockMvc.perform(post("/api/courses")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(courseJson))
                .andExpect(status().isForbidden());
    }

    @Test
    void getStudent_OtherStudentProfile_Returns403() throws Exception {
        mockMvc.perform(get("/api/students/" + bobStudent.getId())
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void getStudent_OwnProfile_Returns200WithoutPasswordHash()
            throws Exception {
        mockMvc.perform(get("/api/students/" + aliceStudent.getId())
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Test Alice"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void createCourse_AdminWithInvalidBody_Returns400()
            throws Exception {
        String invalidJson = """
                {
                    "courseCode": "",
                    "courseName": "Invalid Course",
                    "credits": 3,
                    "capacity": 20
                }
                """;

        mockMvc.perform(post("/api/courses")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"));
    }
}