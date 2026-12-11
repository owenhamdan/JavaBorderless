package com.borderless.web.form;

import com.borderless.dto.CreateCandidateRequest;

/**
 * Backs the "Add a candidate" page. Every field holds the text exactly as the user typed it,
 * so the page can show it again when something needs correcting.
 * The three list fields take values separated by commas.
 */
public class CandidateForm implements RequestForm<CreateCandidateRequest> {

    private String fullName = "";
    private String citizenship = "";
    private String workRights = "";
    private String visaPathways = "";
    private String skills = "";

    @Override
    public CreateCandidateRequest toRequest() {
        return new CreateCandidateRequest(
                fullName,
                citizenship,
                ListInput.parse(workRights),
                ListInput.parse(visaPathways),
                ListInput.parse(skills));
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getCitizenship() {
        return citizenship;
    }

    public void setCitizenship(String citizenship) {
        this.citizenship = citizenship;
    }

    public String getWorkRights() {
        return workRights;
    }

    public void setWorkRights(String workRights) {
        this.workRights = workRights;
    }

    public String getVisaPathways() {
        return visaPathways;
    }

    public void setVisaPathways(String visaPathways) {
        this.visaPathways = visaPathways;
    }

    public String getSkills() {
        return skills;
    }

    public void setSkills(String skills) {
        this.skills = skills;
    }
}
