package com.borderless.persistence;

import com.borderless.eligibility.JobOpportunity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "job_posting")
public class JobPosting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String title;

    @Column(nullable = false)
    private String employer;

    @Column(nullable = false)
    private String country;

    @Column(nullable = false)
    private boolean sponsors;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "job_required_skills", joinColumns = @JoinColumn(name = "job_id"))
    @Column(name = "skill", nullable = false)
    private Set<String> requiredSkills = new HashSet<>();

    protected JobPosting() {
    }

    public JobPosting(String title, String employer, String country, boolean sponsors,
                      Set<String> requiredSkills) {
        this.title = title;
        this.employer = employer;
        this.country = country;
        this.sponsors = sponsors;
        replace(this.requiredSkills, requiredSkills);
    }

    public JobOpportunity toJobOpportunity() {
        return new JobOpportunity(country, sponsors, requiredSkills);
    }

    public Long getId() {
        return id;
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

    public Set<String> getRequiredSkills() {
        return Collections.unmodifiableSet(requiredSkills);
    }

    public void setRequiredSkills(Set<String> requiredSkills) {
        replace(this.requiredSkills, requiredSkills);
    }

    private static void replace(Set<String> target, Set<String> values) {
        target.clear();
        if (values != null) {
            target.addAll(values);
        }
    }
}
