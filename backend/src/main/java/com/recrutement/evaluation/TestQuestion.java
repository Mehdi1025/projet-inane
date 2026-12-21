package com.recrutement.evaluation;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "test_question")
public class TestQuestion {

	@EmbeddedId
	private TestQuestionId id = new TestQuestionId();

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@MapsId("testId")
	@JoinColumn(name = "test_id", nullable = false)
	private EvaluationTest test;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@MapsId("questionId")
	@JoinColumn(name = "question_id", nullable = false)
	private Question question;

	@Column(nullable = false)
	private int ordre;

	public TestQuestion(EvaluationTest test, Question question, int ordre) {
		this.test = test;
		this.question = question;
		this.ordre = ordre;
		this.id = new TestQuestionId(test.getId(), question.getId());
	}

}