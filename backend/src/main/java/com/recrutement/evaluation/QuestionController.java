package com.recrutement.evaluation;

import com.recrutement.evaluation.dto.QuestionRequest;
import com.recrutement.evaluation.dto.QuestionResponse;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Banque de questions : RH et recruteurs uniquement. */
@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
public class QuestionController {

	private final QuestionService questionService;

	@GetMapping
	public List<QuestionResponse> lister(@RequestParam(required = false) TypeQuestion type) {
		return questionService.lister(type);
	}

	@GetMapping("/{id}")
	public QuestionResponse obtenir(@PathVariable UUID id) {
		return questionService.obtenir(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public QuestionResponse creer(@Valid @RequestBody QuestionRequest request) {
		return questionService.creer(request);
	}

	@PutMapping("/{id}")
	public QuestionResponse modifier(@PathVariable UUID id, @Valid @RequestBody QuestionRequest request) {
		return questionService.modifier(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void supprimer(@PathVariable UUID id) {
		questionService.supprimer(id);
	}

}
