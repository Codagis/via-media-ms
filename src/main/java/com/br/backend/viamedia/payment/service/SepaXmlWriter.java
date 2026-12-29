package com.br.backend.viamedia.payment.service;

import com.br.backend.viamedia.commons.vo.Iban;
import com.br.backend.viamedia.payment.entity.PaymentBatch;
import com.br.backend.viamedia.payment.entity.PaymentBatchItem;
import org.springframework.stereotype.Component;

import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Escreve um lote como transferência SEPA no formato ISO 20022 {@code pain.001.001.03}, para importar no homebanking:
 * um bloco de pagamento a partir da conta de quem paga, com uma transferência por recibo (IBAN, nome, valor em euro e
 * descritivo). O mesmo lote dá sempre o mesmo ficheiro.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Component
public class SepaXmlWriter {

	private static final String NAMESPACE = "urn:iso:std:iso:20022:tech:xsd:pain.001.001.03";

	private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");

	private static final DateTimeFormatter CREATED_AT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

	private static final String NOT_PROVIDED = "NOTPROVIDED";

	public byte[] write(PaymentBatch batch, String debtorName, Iban debtorIban) {
		List<PaymentBatchItem> items = batch.items();
		String count = String.valueOf(items.size());
		String total = amount(batch.getTotal().amount());
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		try {
			XMLStreamWriter xml = XMLOutputFactory.newFactory().createXMLStreamWriter(output, StandardCharsets.UTF_8.name());
			xml.writeStartDocument(StandardCharsets.UTF_8.name(), "1.0");
			xml.writeStartElement("Document");
			xml.writeDefaultNamespace(NAMESPACE);
			xml.writeStartElement("CstmrCdtTrfInitn");

			xml.writeStartElement("GrpHdr");
			text(xml, "MsgId", batch.getReference());
			text(xml, "CreDtTm", CREATED_AT.format(batch.getExportedAt().truncatedTo(ChronoUnit.SECONDS).atZone(LISBON)));
			text(xml, "NbOfTxs", count);
			text(xml, "CtrlSum", total);
			xml.writeStartElement("InitgPty");
			text(xml, "Nm", debtorName);
			xml.writeEndElement();
			xml.writeEndElement();

			xml.writeStartElement("PmtInf");
			text(xml, "PmtInfId", batch.getReference());
			text(xml, "PmtMtd", "TRF");
			text(xml, "BtchBookg", "true");
			text(xml, "NbOfTxs", count);
			text(xml, "CtrlSum", total);
			xml.writeStartElement("PmtTpInf");
			xml.writeStartElement("SvcLvl");
			text(xml, "Cd", "SEPA");
			xml.writeEndElement();
			xml.writeEndElement();
			text(xml, "ReqdExctnDt", batch.getExecutionDate().toString());
			xml.writeStartElement("Dbtr");
			text(xml, "Nm", debtorName);
			xml.writeEndElement();
			account(xml, "DbtrAcct", debtorIban);
			xml.writeStartElement("DbtrAgt");
			xml.writeStartElement("FinInstnId");
			xml.writeStartElement("Othr");
			text(xml, "Id", NOT_PROVIDED);
			xml.writeEndElement();
			xml.writeEndElement();
			xml.writeEndElement();
			text(xml, "ChrgBr", "SLEV");
			for (PaymentBatchItem item : items) {
				transfer(xml, item);
			}
			xml.writeEndElement();

			xml.writeEndElement();
			xml.writeEndElement();
			xml.writeEndDocument();
			xml.close();
		}
		catch (XMLStreamException exception) {
			throw new IllegalStateException("Não foi possível escrever o ficheiro SEPA.", exception);
		}
		return output.toByteArray();
	}

	private static void transfer(XMLStreamWriter xml, PaymentBatchItem item) throws XMLStreamException {
		xml.writeStartElement("CdtTrfTxInf");
		xml.writeStartElement("PmtId");
		text(xml, "EndToEndId", item.getEndToEndId());
		xml.writeEndElement();
		xml.writeStartElement("Amt");
		xml.writeStartElement("InstdAmt");
		xml.writeAttribute("Ccy", "EUR");
		xml.writeCharacters(amount(item.getAmount().amount()));
		xml.writeEndElement();
		xml.writeEndElement();
		xml.writeStartElement("Cdtr");
		text(xml, "Nm", item.getBeneficiaryName());
		xml.writeEndElement();
		account(xml, "CdtrAcct", item.getIban());
		xml.writeStartElement("RmtInf");
		text(xml, "Ustrd", item.getRemittanceInfo());
		xml.writeEndElement();
		xml.writeEndElement();
	}

	private static void account(XMLStreamWriter xml, String element, Iban iban) throws XMLStreamException {
		xml.writeStartElement(element);
		xml.writeStartElement("Id");
		text(xml, "IBAN", iban.value());
		xml.writeEndElement();
		xml.writeEndElement();
	}

	private static void text(XMLStreamWriter xml, String element, String value) throws XMLStreamException {
		xml.writeStartElement(element);
		xml.writeCharacters(value);
		xml.writeEndElement();
	}

	private static String amount(BigDecimal value) {
		return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
	}

}
