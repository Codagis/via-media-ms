package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.campaign.enums.PaymentResponsibility;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.payment.enums.FiscalDocumentType;
import com.br.backend.viamedia.payment.enums.PayoutStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Pedido de pagamento de uma frota ou de um independente (T-04.04): prestação, período, valores sem IVA e de IVA, carros, estado, quem paga, documento fiscal, comprovativo e linha do tempo. A consulta preenche as colunas (com o {@code BeanPropertyRowMapper}); o serviço junta os carros, a linha do tempo e o documento.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Data
public class PayoutRequestDto {

	private UUID id;

	private UUID beneficiaryOrgId;

	private String beneficiaryName;

	private OrganizationType beneficiaryType;

	private String iban;

	private UUID campaignId;

	private String campaignTitle;

	private LocalDate periodFrom;

	private LocalDate periodTo;

	private int installment;

	private LocalDate dueOn;

	private BigDecimal amount;

	private BigDecimal vatAmount;

	private List<PayoutLineDto> lines = List.of();

	private PayoutStatus status;

	private PaymentResponsibility paidBy;

	private String payerName;

	private FiscalDocumentDto invoice;

	private boolean fundsReceived;

	private String rejectionReason;

	private UUID batchId;

	private Instant exportedAt;

	private List<PayoutHistoryDto> history = List.of();

	private Instant requestedAt;

	private Instant paidAt;

	private String paidProofName;

	@JsonIgnore
	private FiscalDocumentType invoiceType;

	@JsonIgnore
	private UUID invoiceFileId;

	@JsonIgnore
	private String invoiceFileName;

	@JsonIgnore
	private String invoiceNumber;

	@JsonIgnore
	private BigDecimal invoiceAmount;

	@JsonIgnore
	private Instant invoiceUploadedAt;

}
