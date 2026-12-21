package com.recrutement.evaluation;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.UUID;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode
@Embeddable
public class TestQuestionId implements Serializable {

	@Column(name = "test_id", nullable = false)
	private UUID testId;

	@Column(name = "question_id", nullable = false)
	private UUID questionId;

	public TestQuestionId(UUID testId, UUID questionId) {
		this.testId = testId;
		this.questionId = questionId;
	}

}