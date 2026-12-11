package com.borderless.web.form;

import com.borderless.dto.CreateJobRequest;

/**
 * Backs the "Add a job" page. Required skills are typed as one line, separated by commas.
 * The sponsorship tick box is always sent as true or false, never left undecided.
 */
public class JobForm implements RequestForm<CreateJobRequest> {

    private String title = "";
    private String employer = "";
    private String country = "";
    private boolean sponsors;
    private String requiredSkills = "";

    @Override
    public CreateJobRequest toRequest() {
        return new CreateJobRequest(title, employer, country, sponsors, ListInput.parse(requiredSkills));
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getEmployer() {
        return employer;
    }

    public void setEmployer(String employer) {
        this.employer = employer;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public boolean isSponsors() {
        return sponsors;
    }

    public void setSponsors(boolean sponsors) {
        this.sponsors = sponsors;
    }

    public String getRequiredSkills() {
        return requiredSkills;
    }

    public void setRequiredSkills(String requiredSkills) {
        this.requiredSkills = requiredSkills;
    }
}
