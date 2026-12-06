package br.com.mediclinic.util;

import br.com.mediclinic.model.Consulta;
import br.com.mediclinic.model.Medico;
import br.com.mediclinic.model.Paciente;
import br.com.mediclinic.model.Receita;
import br.com.mediclinic.model.StatusConsulta;
import br.com.mediclinic.support.ObjetosDeTeste;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PdfReceitaGeneratorTest {

    private final PdfReceitaGenerator gerador = new PdfReceitaGenerator();

    @Test
    @DisplayName("Gera um PDF válido de uma página com os dados do paciente, do médico e da prescrição")
    void deveGerarPdfComOsDadosDaReceita() throws IOException {
        Paciente paciente = ObjetosDeTeste.paciente(1L, "Maria Silva", ObjetosDeTeste.CPF_VALIDO,
                "maria@example.com", "(34) 99999-1111");
        Medico medico = ObjetosDeTeste.medico(2L, "Dra. Helena Ribeiro", "CRM/SP 334455",
                ObjetosDeTeste.especialidade("Cardiologia"));
        Consulta consulta = ObjetosDeTeste.consulta(3L, paciente, medico,
                LocalDateTime.of(2026, 11, 20, 9, 0), StatusConsulta.FINALIZADA);
        Receita receita = ObjetosDeTeste.receita(4L, consulta,
                "Losartana potássica 50 mg - 1 comprimido pela manhã.\nRetorno em 90 dias.",
                LocalDateTime.of(2026, 11, 20, 9, 40));

        byte[] pdf = gerador.gerar(receita);

        assertThat(new String(pdf, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");
        try (PDDocument documento = Loader.loadPDF(pdf)) {
            assertThat(documento.getNumberOfPages()).isEqualTo(1);
            String texto = new PDFTextStripper().getText(documento);
            assertThat(texto)
                    .contains("Maria Silva")
                    .contains("529.982.247-25")
                    .contains("Dra. Helena Ribeiro")
                    .contains("Cardiologia")
                    .contains("Losartana")
                    .contains("Retorno em 90 dias");
        }
    }

    @Test
    @DisplayName("Quebra textos longos em linhas curtas e preserva as quebras de linha originais")
    void deveQuebrarLinhasLongas() {
        String palavra = "medicamento ";
        String textoLongo = palavra.repeat(30).trim();

        List<String> linhas = PdfReceitaGenerator.quebrarLinhas(textoLongo + "\nsegunda linha");

        assertThat(linhas).hasSizeGreaterThan(2);
        assertThat(linhas).allSatisfy(linha -> assertThat(linha.length()).isLessThanOrEqualTo(88));
        assertThat(linhas).endsWith("segunda linha");
    }
}
