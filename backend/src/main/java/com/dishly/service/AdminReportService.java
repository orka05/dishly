package com.dishly.service;

import java.util.List;

import com.dishly.dto.AdminReport;
import com.dishly.dto.ReportDecision;

public interface AdminReportService {

	/** Lists reports that were not withdrawn, most recently created or decided first. */
	List<AdminReport> list();

	AdminReport get(long id);

	/**
	 * Accepts or rejects a new report. Accepting either removes the content or asks its owner to correct it.
	 * The reporter and, when content is affected, its owner are notified.
	 */
	void decide(long adminId, long id, ReportDecision decision);
}
