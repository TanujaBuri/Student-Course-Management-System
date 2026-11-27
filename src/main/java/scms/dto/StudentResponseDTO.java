package scms.dto;

public class StudentResponseDTO {

    private Long id;
    private UserSummaryDTO user;
    private String fullName;
    private String department;
    private Integer year;

    public StudentResponseDTO(Long id, UserSummaryDTO user,
                               String fullName, String department,
                               Integer year) {
        this.id = id;
        this.user = user;
        this.fullName = fullName;
        this.department = department;
        this.year = year;
    }

    public Long getId() {
        return id;
    }

    public UserSummaryDTO getUser() {
        return user;
    }

    public String getFullName() {
        return fullName;
    }

    public String getDepartment() {
        return department;
    }

    public Integer getYear() {
        return year;
    }
}