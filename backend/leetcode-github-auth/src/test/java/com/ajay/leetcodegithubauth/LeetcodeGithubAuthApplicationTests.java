package com.ajay.leetcodegithubauth;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties={
		"github.client-id=test-client",
		"github.client-secret=test-secret",
		"github.redirect-uri=test-redirect-uri"
})
class LeetcodeGithubAuthApplicationTests {

	@Test
	void contextLoads() {
	}

}
