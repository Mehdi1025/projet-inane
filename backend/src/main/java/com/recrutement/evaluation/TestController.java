package com.recrutement.evaluation;

import com.recrutement.evaluation.dto.TestRequest;
import com.recrutement.evaluation.dto.TestResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Composition des tests : RH et recruteurs uniquement. */
@RestController
@RequestMapping("/api/tests")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
public class TestController {

	private final TestService testService;

	@GetMapping
	public List<TestResponse> lister() {
		return testService.lister();
	}

	@GetMapping("/{id}")
	public TestResponse obtenir(@PathVariable UUID id) {
		return testService.obtenir(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public TestResponse creer(@Valid @RequestBody TestRequest request) {
		return testService.creer(request);
	}

	@PutMapping("/{id}")
	public TestResponse modifier(@PathVariable UUID id, @Valid @RequestBody TestRequest request) {
		return testService.modifier(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void supprimer(@PathVariable UUID id) {
		testService.supprimer(id);
	}

}
