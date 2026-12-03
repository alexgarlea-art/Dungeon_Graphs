public record Adiacenza<T>(T nodo, float peso) {

    @Override
    public String toString() {
        return nodo + "(peso = " + peso + ")";
    }
}