package com.recrutement;

import com.recrutement.support.MockJpaRepositoriesConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import(MockJpaRepositoriesConfiguration.class)
class RecrutementApplicationTests {

	@Test
	void contextLoads() {
	}

}