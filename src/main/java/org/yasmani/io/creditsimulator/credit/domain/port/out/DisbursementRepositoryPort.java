package org.yasmani.io.creditsimulator.credit.domain.port.out;

import org.yasmani.io.creditsimulator.credit.domain.model.Disbursement;

public interface DisbursementRepositoryPort {
  Disbursement register(Disbursement value);
}
