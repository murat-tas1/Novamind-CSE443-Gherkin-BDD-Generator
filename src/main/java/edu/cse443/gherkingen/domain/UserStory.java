package edu.cse443.gherkingen.domain;

import java.util.Objects;

/** A user story with its role, capability and benefit. Missing parts are empty strings. */
public final class UserStory extends Requirement {

    private final String role;
    private final String capability;
    private final String benefit;
    private final TextSpan roleSpan;
    private final TextSpan capabilitySpan;
    private final TextSpan benefitSpan;

    /** Creates the parsed form of {@code source}; identifier, text, time and state are taken over. */
    public UserStory(Requirement source, TextSpan roleSpan, TextSpan capabilitySpan, TextSpan benefitSpan) {
        super(source.getId(), source.getRawText(), RequirementFormat.USER_STORY, source.getSubmittedAt(),
                source.getStatus());
        this.roleSpan = Objects.requireNonNull(roleSpan);
        this.capabilitySpan = Objects.requireNonNull(capabilitySpan);
        this.benefitSpan = Objects.requireNonNull(benefitSpan);
        this.role = roleSpan.in(source.getRawText());
        this.capability = capabilitySpan.in(source.getRawText());
        this.benefit = benefitSpan.in(source.getRawText());
    }

    /** Returns the role without its article. */
    public String getRole() {
        return role;
    }

    /** Returns the text after "I want". */
    public String getCapability() {
        return capability;
    }

    /** Returns the text after "so that". */
    public String getBenefit() {
        return benefit;
    }

    /** Returns the position of the role. */
    public TextSpan getRoleSpan() {
        return roleSpan;
    }

    /** Returns the position of the capability. */
    public TextSpan getCapabilitySpan() {
        return capabilitySpan;
    }

    /** Returns the position of the benefit. */
    public TextSpan getBenefitSpan() {
        return benefitSpan;
    }

    @Override
    public String describe() {
        return "User Story";
    }
}
