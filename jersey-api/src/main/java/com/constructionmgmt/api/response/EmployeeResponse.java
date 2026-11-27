package com.constructionmgmt.api.response;

/** One employee in GET /projects/{projectId}/employees. */
public class EmployeeResponse {
    private final long employeeId;
    private final String employeeNumber;
    private final String firstName;
    private final String lastName;
    private final String jobTitle;
    private final String employmentStatus;

    public EmployeeResponse(long employeeId, String employeeNumber, String firstName, String lastName,
                            String jobTitle, String employmentStatus) {
        this.employeeId = employeeId;
        this.employeeNumber = employeeNumber;
        this.firstName = firstName;
        this.lastName = lastName;
        this.jobTitle = jobTitle;
        this.employmentStatus = employmentStatus;
    }

    public long getEmployeeId() { return employeeId; }
    public String getEmployeeNumber() { return employeeNumber; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getJobTitle() { return jobTitle; }
    public String getEmploymentStatus() { return employmentStatus; }
}
