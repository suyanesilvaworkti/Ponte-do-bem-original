package br.com.pontedobem.enums;

public enum NivelPrioridade {
    BAIXA(1),
    MEDIA(2),
    ALTA(3),
    URGENTE(4);

    private final int peso;

    NivelPrioridade(int peso) {
        this.peso = peso;
    }

    public int getPeso() {
        return peso;
    }
}
