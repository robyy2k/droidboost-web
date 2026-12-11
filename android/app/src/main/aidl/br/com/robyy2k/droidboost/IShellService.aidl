package br.com.robyy2k.droidboost;

interface IShellService {
    // Executa via sh -c com identidade shell (UID 2000). Retorna "exitCode\nsaida".
    String exec(String command) = 1;
    void destroy() = 16777114;
}
