package com.borderless.persistence;

import com.borderless.eligibility.Candidate;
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
@Table(name = "candidate_profile")
public class CandidateProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, unique = true)
    private String fullName;

    @Column(nullable = false)
    private String citizenship;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "candidate_work_rights", joinColumns = @JoinColumn(name = "candidate_id"))
    @Column(name = "country_code", nullable = false)
    private Set<String> workRights = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "candidate_visa_pathways", joinColumns = @JoinColumn(name = "candidate_id"))
    @Column(name = "country_code", nullable = false)
    private Set<String> visaPathways = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "candidate_skills", joinColumns = @JoinColumn(name = "candidate_id"))
    @Column(name = "skill", nullable = false)
    private Set<String> skills = new HashSet<>();

    protected CandidateProfile() {
    }

    public CandidateProfile(String fullName, String citizenship, Set<String> workRights,
                            Set<String> visaPathways, Set<String> skills) {
        this.fullName = fullName;
        this.citizenship = citizenship;
        replace(this.workRights, workRights);
        replace(this.visaPathways, visaPathways);
        replace(this.skills, skills);
    }

    public Candidate toCandidate() {
        return new Candidate(citizenship, workRights, visaPathways, skills);
    }

    public Long getId() {
        return id;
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

    public Set<String> getWorkRights() {
        return Collections.unmodifiableSet(workRights);
    }

    public void setWorkRights(Set<String> workRights) {
        replace(this.workRights, workRights);
    }

    public Set<String> getVisaPathways() {
        return Collections.unmodifiableSet(visaPathways);
    }

    public void setVisaPathways(Set<String> visaPathways) {
        replace(this.visaPathways, visaPathways);
    }

    public Set<String> getSkills() {
        return Collections.unmodifiableSet(skills);
    }

    public void setSkills(Set<String> skills) {
        replace(this.skills, skills);
    }


    private static void replace(Set<String> target, Set<String> values) {
        target.clear();
        if (values != null) {
            target.addAll(values);
        }
    }
}
