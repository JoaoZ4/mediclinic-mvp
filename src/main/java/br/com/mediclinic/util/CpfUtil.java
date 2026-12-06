package br.com.mediclinic.util;

/** Operações sobre CPF: normalização, validação dos dígitos verificadores e formatação. */
public final class CpfUtil {

    private CpfUtil() {
    }

    /** Remove tudo que não for dígito (pontos, traço, espaços). Nulo vira texto vazio. */
    public static String normalizar(String cpf) {
        return cpf == null ? "" : cpf.replaceAll("\\D", "");
    }

    public static boolean valido(String cpf) {
        String digitos = normalizar(cpf);
        if (digitos.length() != 11 || digitos.chars().distinct().count() == 1) {
            return false; // tamanho errado ou sequência repetida (111.111.111-11)
        }
        return calcularDigito(digitos, 9) == digitos.charAt(9) - '0'
                && calcularDigito(digitos, 10) == digitos.charAt(10) - '0';
    }

    public static String formatar(String cpf) {
        String digitos = normalizar(cpf);
        if (digitos.length() != 11) {
            return cpf == null ? "" : cpf;
        }
        return digitos.substring(0, 3) + "." + digitos.substring(3, 6) + "."
                + digitos.substring(6, 9) + "-" + digitos.substring(9);
    }

    private static int calcularDigito(String digitos, int quantidade) {
        int soma = 0;
        for (int i = 0; i < quantidade; i++) {
            soma += (digitos.charAt(i) - '0') * (quantidade + 1 - i);
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
