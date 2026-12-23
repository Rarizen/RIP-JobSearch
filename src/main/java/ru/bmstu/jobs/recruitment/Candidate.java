package ru.bmstu.jobs.recruitment;

import jakarta.persistence.*;
import java.util.*;

@Entity
@Table(name = "candidates")
class Candidate {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    String name;
    String email;
    @ElementCollection
    @CollectionTable(name = "candidate_skills", joinColumns = @JoinColumn(name = "candidate_id"))
    @OrderColumn(name = "position_index")
    @Column(name = "skill")
    List<String> skills = new ArrayList<>();

    protected Candidate() {}

    Candidate(RecruitmentDto.CandidateRequest input) {
        name = input.name();
        email = input.email();
        skills.addAll(input.skills());
    }

    public Long getId() { return id; }
}
