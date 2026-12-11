package com.assessment.waitlist;

import com.assessment.waitlist.model.CourseOffering;
import com.assessment.waitlist.model.Learner;
import com.assessment.waitlist.repository.InMemoryLearnerRepository;
import com.assessment.waitlist.repository.InMemoryOfferingRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class CourseWaitlistApplication {
    public static void main(String[] args) {
        SpringApplication.run(CourseWaitlistApplication.class, args);
    }

    @Bean
    CommandLineRunner seedData(InMemoryOfferingRepository offerings, InMemoryLearnerRepository learners) {
        return args -> {
            offerings.save(new CourseOffering(1L, "Distributed Systems", 2));
            learners.save(new Learner(101L, "Aarav", true));
            learners.save(new Learner(102L, "Diya", true));
            learners.save(new Learner(103L, "Kabir", false));
            learners.save(new Learner(104L, "Meera", true));
        };
    }
}
