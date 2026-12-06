package br.com.mediclinic.util;

import br.com.mediclinic.model.Consulta;
import br.com.mediclinic.model.Receita;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Gera o PDF de uma receita (uma página A4) com Apache PDFBox. */
@Component
public class PdfReceitaGenerator {

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final float MARGEM = 56f;
    private static final int MAXIMO_CARACTERES_POR_LINHA = 88;

    public byte[] gerar(Receita receita) {
        Consulta consulta = receita.getConsulta();

        try (PDDocument documento = new PDDocument();
             ByteArrayOutputStream saida = new ByteArrayOutputStream()) {

            PDPage pagina = new PDPage(PDRectangle.A4);
            documento.addPage(pagina);
            PDType1Font normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDType1Font negrito = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

            try (PDPageContentStream tela = new PDPageContentStream(documento, pagina)) {
                float y = 780f;
                y = linha(tela, negrito, 22, y, "MediClinic");
                y = linha(tela, normal, 12, y, "Receita Médica Digital");
                y = divisoria(tela, y);

                y = linha(tela, negrito, 11, y, "Paciente: " + consulta.getPaciente().getNome());
                y = linha(tela, normal, 11, y, "CPF: " + consulta.getPaciente().getCpfFormatado());
                y = linha(tela, negrito, 11, y,
                        "Médico: " + consulta.getMedico().getNome() + " - " + consulta.getMedico().getCrm());
                y = linha(tela, normal, 11, y,
                        "Especialidade: " + consulta.getMedico().getEspecialidade().getNome());
                y = linha(tela, normal, 11, y, "Data da consulta: " + DATA_HORA.format(consulta.getDataHora()));
                y = linha(tela, normal, 11, y, "Receita emitida em: " + DATA_HORA.format(receita.getEmitidaEm()));
                y = divisoria(tela, y);

                y = linha(tela, negrito, 13, y, "Prescrição");
                for (String linhaDoTexto : quebrarLinhas(receita.getConteudo())) {
                    y = linha(tela, normal, 11, y, linhaDoTexto);
                }

                linhaFixa(tela, normal, 8, 40f,
                        "Documento de demonstração gerado pelo MVP MediClinic. Sem validade legal.");
            }

            documento.save(saida);
            return saida.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gerar o PDF da receita.", e);
        }
    }

    private float linha(PDPageContentStream tela, PDType1Font fonte, float tamanho, float y, String texto)
            throws IOException {
        linhaFixa(tela, fonte, tamanho, y, texto);
        return y - tamanho * 1.7f;
    }

    private void linhaFixa(PDPageContentStream tela, PDType1Font fonte, float tamanho, float y, String texto)
            throws IOException {
        tela.beginText();
        tela.setFont(fonte, tamanho);
        tela.newLineAtOffset(MARGEM, y);
        tela.showText(limpar(texto));
        tela.endText();
    }

    private float divisoria(PDPageContentStream tela, float y) throws IOException {
        float yLinha = y + 6f;
        tela.moveTo(MARGEM, yLinha);
        tela.lineTo(PDRectangle.A4.getWidth() - MARGEM, yLinha);
        tela.stroke();
        return y - 14f;
    }

    /** Quebra o texto em linhas de largura limitada, respeitando as quebras já existentes. */
    static List<String> quebrarLinhas(String texto) {
        List<String> linhas = new ArrayList<>();
        for (String paragrafo : texto.split("\\R", -1)) {
            StringBuilder atual = new StringBuilder();
            for (String palavra : paragrafo.split(" ")) {
                if (atual.length() > 0 && atual.length() + 1 + palavra.length() > MAXIMO_CARACTERES_POR_LINHA) {
                    linhas.add(atual.toString());
                    atual.setLength(0);
                }
                if (atual.length() > 0) {
                    atual.append(' ');
                }
                atual.append(palavra);
            }
            linhas.add(atual.toString());
        }
        return linhas;
    }

    /** As fontes padrão do PDF só aceitam o conjunto Latin-1/WinAnsi; o resto vira "?". */
    private static String limpar(String texto) {
        StringBuilder limpo = new StringBuilder(texto.length());
        for (char c : texto.toCharArray()) {
            boolean permitido = c == '–' || c == '—' || c == '•' || (c >= 32 && c <= 255 && c != 127);
            limpo.append(permitido ? c : '?');
        }
        return limpo.toString();
    }
}
