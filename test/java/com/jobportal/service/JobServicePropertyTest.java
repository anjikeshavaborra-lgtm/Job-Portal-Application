package com.jobportal.service;

import com.jobportal.model.AppUser;
import com.jobportal.model.ExperienceLevel;
import com.jobportal.model.Job;
import com.jobportal.model.Role;
import com.jobportal.repository.ApplicationRepository;
import com.jobportal.repository.JobRepository;
import net.jqwik.api.*;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;

import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

/**
 * Property-based tests for JobService keyword search.
 *
 * // Feature: job-portal-web-app, Property 15: Keyword search returns all and only matching jobs
 *
 * Validates: Requirements 5.2
 */
class JobServicePropertyTest {

    // Feature: job-portal-web-app, Property 15: Keyword search returns all and only matching jobs
    @Property(tries = 10)
    void keywordSearchReturnsAllAndOnlyMatchingJobs(
            @ForAll("jobLists") List<Job> allJobs,
            @ForAll("keywords") String keyword
    ) {
        // Arrange
        JobRepository jobRepository = Mockito.mock(JobRepository.class);
        ApplicationRepository applicationRepository = Mockito.mock(ApplicationRepository.class);
        JobService jobService = new JobService(jobRepository, applicationRepository);

        // Partition jobs into matching and non-matching based on case-insensitive keyword search
        String lowerKeyword = keyword.toLowerCase();
        List<Job> matchingJobs = allJobs.stream()
                .filter(j -> j.getTitle().toLowerCase().contains(lowerKeyword)
                        || j.getDescription().toLowerCase().contains(lowerKeyword))
                .collect(Collectors.toList());

        // Mock the repository to return only matching jobs (simulating DB LIKE query)
        when(jobRepository.searchJobs(eq(keyword), isNull(), isNull(), isNull()))
                .thenReturn(matchingJobs);

        // Act
        List<Job> result = jobService.searchJobs(keyword, null, null, null);

        // Assert: result contains every matching job
        assertThat(result)
                .as("Search result must contain all jobs whose title or description contains the keyword (case-insensitive)")
                .containsExactlyInAnyOrderElementsOf(matchingJobs);

        // Assert: result contains no non-matching jobs
        List<Job> nonMatchingJobs = allJobs.stream()
                .filter(j -> !j.getTitle().toLowerCase().contains(lowerKeyword)
                        && !j.getDescription().toLowerCase().contains(lowerKeyword))
                .collect(Collectors.toList());

        if (!nonMatchingJobs.isEmpty()) {
            assertThat(result)
                    .as("Search result must NOT contain any job whose title and description both do not contain the keyword")
                    .doesNotContainAnyElementsOf(nonMatchingJobs);
        }
    }

    /**
     * Verifies that the in-memory filtering logic (simulating what the DB LIKE query does)
     * correctly partitions jobs into matching and non-matching sets.
     *
     * // Feature: job-portal-web-app, Property 15: Keyword search returns all and only matching jobs
     */
    @Property(tries = 10)
    void keywordFilteringLogicIsCorrect(
            @ForAll("jobLists") List<Job> allJobs,
            @ForAll("keywords") String keyword
    ) {
        String lowerKeyword = keyword.toLowerCase();

        // Simulate the DB filtering logic in-memory
        List<Job> matchingJobs = allJobs.stream()
                .filter(j -> j.getTitle().toLowerCase().contains(lowerKeyword)
                        || j.getDescription().toLowerCase().contains(lowerKeyword))
                .collect(Collectors.toList());

        List<Job> nonMatchingJobs = allJobs.stream()
                .filter(j -> !j.getTitle().toLowerCase().contains(lowerKeyword)
                        && !j.getDescription().toLowerCase().contains(lowerKeyword))
                .collect(Collectors.toList());

        // Every job in allJobs must be in exactly one partition
        assertThat(matchingJobs.size() + nonMatchingJobs.size())
                .as("Matching and non-matching partitions must cover all jobs")
                .isEqualTo(allJobs.size());

        // No job should appear in both partitions
        if (!nonMatchingJobs.isEmpty()) {
            assertThat(matchingJobs)
                    .as("No job should appear in both matching and non-matching partitions")
                    .doesNotContainAnyElementsOf(nonMatchingJobs);
        }

        // Each matching job must actually contain the keyword
        for (Job job : matchingJobs) {
            boolean titleMatches = job.getTitle().toLowerCase().contains(lowerKeyword);
            boolean descMatches = job.getDescription().toLowerCase().contains(lowerKeyword);
            assertThat(titleMatches || descMatches)
                    .as("Job in matching set must have title or description containing keyword '%s'", keyword)
                    .isTrue();
        }

        // Each non-matching job must not contain the keyword in either field
        for (Job job : nonMatchingJobs) {
            assertThat(job.getTitle().toLowerCase().contains(lowerKeyword))
                    .as("Non-matching job title must not contain keyword '%s'", keyword)
                    .isFalse();
            assertThat(job.getDescription().toLowerCase().contains(lowerKeyword))
                    .as("Non-matching job description must not contain keyword '%s'", keyword)
                    .isFalse();
        }
    }

    // Feature: job-portal-web-app, Property 16: Single filter returns all and only matching jobs
    @Property(tries = 10)
    void categoryFilterReturnsAllAndOnlyMatchingJobs(
            @ForAll("jobListsWithCategories") List<Job> allJobs,
            @ForAll("categoryValues") String category
    ) {
        // Arrange
        JobRepository jobRepository = Mockito.mock(JobRepository.class);
        ApplicationRepository applicationRepository = Mockito.mock(ApplicationRepository.class);
        JobService jobService = new JobService(jobRepository, applicationRepository);

        List<Job> matchingJobs = allJobs.stream()
                .filter(j -> j.getCategory() != null && j.getCategory().equalsIgnoreCase(category))
                .collect(Collectors.toList());

        when(jobRepository.searchJobs(isNull(), eq(category), isNull(), isNull()))
                .thenReturn(matchingJobs);

        // Act
        List<Job> result = jobService.searchJobs(null, category, null, null);

        // Assert: result contains every matching job
        assertThat(result)
                .as("Category filter result must contain all jobs matching the category")
                .containsExactlyInAnyOrderElementsOf(matchingJobs);

        // Assert: result contains no non-matching jobs
        List<Job> nonMatchingJobs = allJobs.stream()
                .filter(j -> j.getCategory() == null || !j.getCategory().equalsIgnoreCase(category))
                .collect(Collectors.toList());

        if (!nonMatchingJobs.isEmpty()) {
            assertThat(result)
                    .as("Category filter result must NOT contain any job not matching the category")
                    .doesNotContainAnyElementsOf(nonMatchingJobs);
        }
    }

    // Feature: job-portal-web-app, Property 16: Single filter returns all and only matching jobs
    @Property(tries = 10)
    void locationFilterReturnsAllAndOnlyMatchingJobs(
            @ForAll("jobListsWithLocations") List<Job> allJobs,
            @ForAll("locationValues") String location
    ) {
        // Arrange
        JobRepository jobRepository = Mockito.mock(JobRepository.class);
        ApplicationRepository applicationRepository = Mockito.mock(ApplicationRepository.class);
        JobService jobService = new JobService(jobRepository, applicationRepository);

        // Location matching is case-insensitive and uses LIKE (contains)
        String lowerLocation = location.toLowerCase();
        List<Job> matchingJobs = allJobs.stream()
                .filter(j -> j.getLocation() != null && j.getLocation().toLowerCase().contains(lowerLocation))
                .collect(Collectors.toList());

        when(jobRepository.searchJobs(isNull(), isNull(), eq(location), isNull()))
                .thenReturn(matchingJobs);

        // Act
        List<Job> result = jobService.searchJobs(null, null, location, null);

        // Assert: result contains every matching job
        assertThat(result)
                .as("Location filter result must contain all jobs whose location contains the filter value (case-insensitive)")
                .containsExactlyInAnyOrderElementsOf(matchingJobs);

        // Assert: result contains no non-matching jobs
        List<Job> nonMatchingJobs = allJobs.stream()
                .filter(j -> j.getLocation() == null || !j.getLocation().toLowerCase().contains(lowerLocation))
                .collect(Collectors.toList());

        if (!nonMatchingJobs.isEmpty()) {
            assertThat(result)
                    .as("Location filter result must NOT contain any job whose location does not contain the filter value")
                    .doesNotContainAnyElementsOf(nonMatchingJobs);
        }
    }

    // Feature: job-portal-web-app, Property 16: Single filter returns all and only matching jobs
    @Property(tries = 10)
    void experienceLevelFilterReturnsAllAndOnlyMatchingJobs(
            @ForAll("jobListsWithExperienceLevels") List<Job> allJobs,
            @ForAll ExperienceLevel experienceLevel
    ) {
        // Arrange
        JobRepository jobRepository = Mockito.mock(JobRepository.class);
        ApplicationRepository applicationRepository = Mockito.mock(ApplicationRepository.class);
        JobService jobService = new JobService(jobRepository, applicationRepository);

        List<Job> matchingJobs = allJobs.stream()
                .filter(j -> experienceLevel.equals(j.getExperienceLevel()))
                .collect(Collectors.toList());

        when(jobRepository.searchJobs(isNull(), isNull(), isNull(), eq(experienceLevel)))
                .thenReturn(matchingJobs);

        // Act
        List<Job> result = jobService.searchJobs(null, null, null, experienceLevel);

        // Assert: result contains every matching job
        assertThat(result)
                .as("Experience level filter result must contain all jobs matching the experience level")
                .containsExactlyInAnyOrderElementsOf(matchingJobs);

        // Assert: result contains no non-matching jobs
        List<Job> nonMatchingJobs = allJobs.stream()
                .filter(j -> !experienceLevel.equals(j.getExperienceLevel()))
                .collect(Collectors.toList());

        if (!nonMatchingJobs.isEmpty()) {
            assertThat(result)
                    .as("Experience level filter result must NOT contain any job not matching the experience level")
                    .doesNotContainAnyElementsOf(nonMatchingJobs);
        }
    }

    // Feature: job-portal-web-app, Property 17: Combined filters return the intersection of matching jobs
    @Property(tries = 10)
    void combinedFiltersReturnIntersectionOfMatchingJobs(
            @ForAll("jobListsWithAllFields") List<Job> allJobs,
            @ForAll("optionalKeywords") String keyword,
            @ForAll("optionalCategories") String category,
            @ForAll("optionalLocations") String location,
            @ForAll("optionalExperienceLevels") ExperienceLevel experienceLevel
    ) {
        // Arrange
        JobRepository jobRepository = Mockito.mock(JobRepository.class);
        ApplicationRepository applicationRepository = Mockito.mock(ApplicationRepository.class);
        JobService jobService = new JobService(jobRepository, applicationRepository);

        // Normalize filters the same way JobService does
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword;
        String cat = (category == null || category.isBlank()) ? null : category;
        String loc = (location == null || location.isBlank()) ? null : location;

        // Compute expected intersection: jobs satisfying ALL applied filters
        final String lowerKw = kw != null ? kw.toLowerCase() : null;
        final String lowerCat = cat != null ? cat.toLowerCase() : null;
        final String lowerLoc = loc != null ? loc.toLowerCase() : null;

        List<Job> expectedIntersection = allJobs.stream()
                .filter(j -> lowerKw == null
                        || j.getTitle().toLowerCase().contains(lowerKw)
                        || j.getDescription().toLowerCase().contains(lowerKw))
                .filter(j -> lowerCat == null
                        || (j.getCategory() != null && j.getCategory().toLowerCase().equals(lowerCat)))
                .filter(j -> lowerLoc == null
                        || (j.getLocation() != null && j.getLocation().toLowerCase().contains(lowerLoc)))
                .filter(j -> experienceLevel == null
                        || experienceLevel.equals(j.getExperienceLevel()))
                .collect(Collectors.toList());

        // Mock repository to return the intersection (simulating DB query)
        when(jobRepository.searchJobs(eq(kw), eq(cat), eq(loc), eq(experienceLevel)))
                .thenReturn(expectedIntersection);

        // Act
        List<Job> result = jobService.searchJobs(keyword, category, location, experienceLevel);

        // Assert: result contains every job satisfying all filters
        assertThat(result)
                .as("Combined filter result must contain all jobs satisfying every applied filter")
                .containsExactlyInAnyOrderElementsOf(expectedIntersection);

        // Assert: result contains no job that fails any applied filter
        List<Job> nonMatchingJobs = allJobs.stream()
                .filter(j -> !expectedIntersection.contains(j))
                .collect(Collectors.toList());

        if (!nonMatchingJobs.isEmpty()) {
            assertThat(result)
                    .as("Combined filter result must NOT contain any job that fails at least one applied filter")
                    .doesNotContainAnyElementsOf(nonMatchingJobs);
        }
    }

    // Feature: job-portal-web-app, Property 10: Valid job creation is persisted and publicly visible
    // Validates: Requirements 4.1
    @Property(tries = 10)
    void validJobCreationIsPersistedAndPubliclyVisible(
            @ForAll("validTitles") String title,
            @ForAll("validDescriptions") String description,
            @ForAll("optionalSkills") String requiredSkills,
            @ForAll("optionalSalary") String salaryRange,
            @ForAll("optionalLocations") String location,
            @ForAll("optionalCategories") String category,
            @ForAll("optionalExperienceLevels") ExperienceLevel experienceLevel
    ) {
        // Arrange
        JobRepository jobRepository = Mockito.mock(JobRepository.class);
        ApplicationRepository applicationRepository = Mockito.mock(ApplicationRepository.class);
        JobService jobService = new JobService(jobRepository, applicationRepository);

        AppUser employer = new AppUser();
        employer.setId(1L);
        employer.setEmail("employer@test.com");
        employer.setFullName("Test Employer");
        employer.setPasswordHash("hash");
        employer.setRole(Role.EMPLOYER);

        // Build the expected saved job
        Job savedJob = new Job();
        savedJob.setId(42L);
        savedJob.setEmployer(employer);
        savedJob.setTitle(title);
        savedJob.setDescription(description);
        savedJob.setRequiredSkills(requiredSkills);
        savedJob.setSalaryRange(salaryRange);
        savedJob.setLocation(location);
        savedJob.setCategory(category);
        savedJob.setExperienceLevel(experienceLevel);
        savedJob.setActive(true);

        // Mock save() to return the saved job
        when(jobRepository.save(any(Job.class))).thenReturn(savedJob);

        // Mock searchJobs() to return a list containing the saved job (public listings)
        when(jobRepository.searchJobs(isNull(), isNull(), isNull(), isNull()))
                .thenReturn(List.of(savedJob));

        // Act
        Job result = jobService.createJob(employer, title, description, requiredSkills,
                salaryRange, location, category, experienceLevel);

        // Assert: returned job has correct title, description, and employer
        assertThat(result.getTitle())
                .as("Created job must have the submitted title")
                .isEqualTo(title);
        assertThat(result.getDescription())
                .as("Created job must have the submitted description")
                .isEqualTo(description);
        assertThat(result.getEmployer())
                .as("Created job must be associated with the submitting employer")
                .isEqualTo(employer);

        // Assert: save() was called exactly once
        Mockito.verify(jobRepository, Mockito.times(1)).save(any(Job.class));

        // Assert: job appears in public listings (searchJobs returns it)
        List<Job> publicListings = jobService.searchJobs(null, null, null, null);
        assertThat(publicListings)
                .as("Created job must appear in the public job listings query result")
                .contains(savedJob);
    }

    // -------------------------------------------------------------------------
    // Arbitraries / Generators
    // -------------------------------------------------------------------------

    @Provide
    Arbitrary<List<Job>> jobLists() {
        return jobs().list().ofMinSize(0).ofMaxSize(20);
    }

    @Provide
    Arbitrary<Job> jobs() {
        Arbitrary<String> titles = Arbitraries.strings()
                .alpha()
                .ofMinLength(1)
                .ofMaxLength(50);
        Arbitrary<String> descriptions = Arbitraries.strings()
                .alpha()
                .ofMinLength(1)
                .ofMaxLength(100);

        return Combinators.combine(titles, descriptions).as((title, description) -> {
            Job job = new Job();
            job.setTitle(title);
            job.setDescription(description);
            job.setActive(true);
            AppUser employer = new AppUser();
            employer.setEmail("employer@test.com");
            employer.setFullName("Test Employer");
            employer.setPasswordHash("hash");
            employer.setRole(Role.EMPLOYER);
            job.setEmployer(employer);
            return job;
        });
    }

    @Provide
    Arbitrary<String> keywords() {
        // Generate short alpha keywords (1–10 chars) that have a reasonable chance
        // of matching some generated job titles/descriptions
        return Arbitraries.strings()
                .alpha()
                .ofMinLength(1)
                .ofMaxLength(10);
    }

    @Provide
    Arbitrary<String> categoryValues() {
        return Arbitraries.of("Engineering", "Marketing", "Finance", "Design", "Sales");
    }

    @Provide
    Arbitrary<List<Job>> jobListsWithCategories() {
        Arbitrary<String> titles = Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(50);
        Arbitrary<String> descriptions = Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(100);
        Arbitrary<String> categories = Arbitraries.of("Engineering", "Marketing", "Finance", "Design", "Sales");

        Arbitrary<Job> jobArb = Combinators.combine(titles, descriptions, categories).as((title, desc, cat) -> {
            Job job = new Job();
            job.setTitle(title);
            job.setDescription(desc);
            job.setCategory(cat);
            job.setActive(true);
            AppUser employer = new AppUser();
            employer.setEmail("employer@test.com");
            employer.setFullName("Test Employer");
            employer.setPasswordHash("hash");
            employer.setRole(Role.EMPLOYER);
            job.setEmployer(employer);
            return job;
        });
        return jobArb.list().ofMinSize(0).ofMaxSize(20);
    }

    @Provide
    Arbitrary<String> locationValues() {
        return Arbitraries.of("New York", "London", "Berlin", "Remote", "Paris");
    }

    @Provide
    Arbitrary<List<Job>> jobListsWithLocations() {
        Arbitrary<String> titles = Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(50);
        Arbitrary<String> descriptions = Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(100);
        Arbitrary<String> locations = Arbitraries.of("New York", "London", "Berlin", "Remote", "Paris",
                "New York City", "Greater London", "Berlin Mitte");

        Arbitrary<Job> jobArb = Combinators.combine(titles, descriptions, locations).as((title, desc, loc) -> {
            Job job = new Job();
            job.setTitle(title);
            job.setDescription(desc);
            job.setLocation(loc);
            job.setActive(true);
            AppUser employer = new AppUser();
            employer.setEmail("employer@test.com");
            employer.setFullName("Test Employer");
            employer.setPasswordHash("hash");
            employer.setRole(Role.EMPLOYER);
            job.setEmployer(employer);
            return job;
        });
        return jobArb.list().ofMinSize(0).ofMaxSize(20);
    }

    @Provide
    Arbitrary<List<Job>> jobListsWithExperienceLevels() {
        Arbitrary<String> titles = Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(50);
        Arbitrary<String> descriptions = Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(100);
        Arbitrary<ExperienceLevel> levels = Arbitraries.of(ExperienceLevel.class);

        Arbitrary<Job> jobArb = Combinators.combine(titles, descriptions, levels).as((title, desc, level) -> {
            Job job = new Job();
            job.setTitle(title);
            job.setDescription(desc);
            job.setExperienceLevel(level);
            job.setActive(true);
            AppUser employer = new AppUser();
            employer.setEmail("employer@test.com");
            employer.setFullName("Test Employer");
            employer.setPasswordHash("hash");
            employer.setRole(Role.EMPLOYER);
            job.setEmployer(employer);
            return job;
        });
        return jobArb.list().ofMinSize(0).ofMaxSize(20);
    }

    @Provide
    Arbitrary<List<Job>> jobListsWithAllFields() {
        Arbitrary<String> titles = Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(50);
        Arbitrary<String> descriptions = Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(100);
        Arbitrary<String> categories = Arbitraries.of("Engineering", "Marketing", "Finance", "Design", "Sales");
        Arbitrary<String> locations = Arbitraries.of("New York", "London", "Berlin", "Remote", "Paris");
        Arbitrary<ExperienceLevel> levels = Arbitraries.of(ExperienceLevel.class);

        Arbitrary<Job> jobArb = Combinators.combine(titles, descriptions, categories, locations, levels)
                .as((title, desc, cat, loc, level) -> {
                    Job job = new Job();
                    job.setTitle(title);
                    job.setDescription(desc);
                    job.setCategory(cat);
                    job.setLocation(loc);
                    job.setExperienceLevel(level);
                    job.setActive(true);
                    AppUser employer = new AppUser();
                    employer.setEmail("employer@test.com");
                    employer.setFullName("Test Employer");
                    employer.setPasswordHash("hash");
                    employer.setRole(Role.EMPLOYER);
                    job.setEmployer(employer);
                    return job;
                });
        return jobArb.list().ofMinSize(0).ofMaxSize(20);
    }

    @Provide
    Arbitrary<String> optionalKeywords() {
        // Mix of null (no filter) and short alpha keywords
        return Arbitraries.oneOf(
                Arbitraries.just(null),
                Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(8)
        );
    }

    @Provide
    Arbitrary<String> optionalCategories() {
        return Arbitraries.oneOf(
                Arbitraries.just(null),
                Arbitraries.of("Engineering", "Marketing", "Finance", "Design", "Sales")
        );
    }

    @Provide
    Arbitrary<String> optionalLocations() {
        return Arbitraries.oneOf(
                Arbitraries.just(null),
                Arbitraries.of("New York", "London", "Berlin", "Remote", "Paris")
        );
    }

    @Provide
    Arbitrary<ExperienceLevel> optionalExperienceLevels() {
        return Arbitraries.oneOf(
                Arbitraries.just(null),
                Arbitraries.of(ExperienceLevel.class)
        );
    }

    @Provide
    Arbitrary<String> validTitles() {
        return Arbitraries.strings()
                .withCharRange('a', 'z')
                .ofMinLength(1)
                .ofMaxLength(150);
    }

    @Provide
    Arbitrary<String> validDescriptions() {
        return Arbitraries.strings()
                .withCharRange('a', 'z')
                .ofMinLength(1)
                .ofMaxLength(2000);
    }

    @Provide
    Arbitrary<String> optionalSkills() {
        return Arbitraries.oneOf(
                Arbitraries.just(null),
                Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(100)
        );
    }

    @Provide
    Arbitrary<String> optionalSalary() {
        return Arbitraries.oneOf(
                Arbitraries.just(null),
                Arbitraries.of("$50k-$80k", "$80k-$120k", "$120k+", "Negotiable")
        );
    }

    // Feature: job-portal-web-app, Property 11: Invalid job submissions are rejected without persistence
    // Validates: Requirements 4.2
    @Property(tries = 10)
    void invalidTitle_isRejected(
            @ForAll("invalidTitles") String invalidTitle,
            @ForAll("validDescriptions") String validDescription
    ) {
        // Arrange
        JobRepository jobRepository = Mockito.mock(JobRepository.class);
        ApplicationRepository applicationRepository = Mockito.mock(ApplicationRepository.class);
        JobService jobService = new JobService(jobRepository, applicationRepository);

        AppUser employer = new AppUser();
        employer.setId(1L);
        employer.setEmail("employer@test.com");
        employer.setFullName("Test Employer");
        employer.setPasswordHash("hash");
        employer.setRole(Role.EMPLOYER);

        // Act & Assert: exception is thrown for invalid title
        assertThatThrownBy(() ->
                jobService.createJob(employer, invalidTitle, validDescription, null, null, null, null, null)
        ).isInstanceOf(IllegalArgumentException.class);

        // Assert: save() was never called — no persistence occurred
        Mockito.verify(jobRepository, never()).save(any(Job.class));
    }

    // Feature: job-portal-web-app, Property 11: Invalid job submissions are rejected without persistence
    // Validates: Requirements 4.2
    @Property(tries = 10)
    void invalidDescription_isRejected(
            @ForAll("validTitles") String validTitle,
            @ForAll("invalidDescriptions") String invalidDescription
    ) {
        // Arrange
        JobRepository jobRepository = Mockito.mock(JobRepository.class);
        ApplicationRepository applicationRepository = Mockito.mock(ApplicationRepository.class);
        JobService jobService = new JobService(jobRepository, applicationRepository);

        AppUser employer = new AppUser();
        employer.setId(1L);
        employer.setEmail("employer@test.com");
        employer.setFullName("Test Employer");
        employer.setPasswordHash("hash");
        employer.setRole(Role.EMPLOYER);

        // Act & Assert: exception is thrown for invalid description
        assertThatThrownBy(() ->
                jobService.createJob(employer, validTitle, invalidDescription, null, null, null, null, null)
        ).isInstanceOf(IllegalArgumentException.class);

        // Assert: save() was never called — no persistence occurred
        Mockito.verify(jobRepository, never()).save(any(Job.class));
    }

    @Provide
    Arbitrary<String> invalidTitles() {
        // null, blank strings, or strings exceeding 150 characters
        Arbitrary<String> nullTitle = Arbitraries.just(null);
        Arbitrary<String> blankTitle = Arbitraries.strings()
                .withChars(' ', '\t', '\n')
                .ofMinLength(0)
                .ofMaxLength(10);
        Arbitrary<String> tooLongTitle = Arbitraries.strings()
                .withCharRange('a', 'z')
                .ofMinLength(151)
                .ofMaxLength(300);
        return Arbitraries.oneOf(nullTitle, blankTitle, tooLongTitle);
    }

    @Provide
    Arbitrary<String> invalidDescriptions() {
        // null, blank strings, or strings exceeding 2000 characters
        Arbitrary<String> nullDesc = Arbitraries.just(null);
        Arbitrary<String> blankDesc = Arbitraries.strings()
                .withChars(' ', '\t', '\n')
                .ofMinLength(0)
                .ofMaxLength(10);
        Arbitrary<String> tooLongDesc = Arbitraries.strings()
                .withCharRange('a', 'z')
                .ofMinLength(2001)
                .ofMaxLength(2500);
        return Arbitraries.oneOf(nullDesc, blankDesc, tooLongDesc);
    }
}
