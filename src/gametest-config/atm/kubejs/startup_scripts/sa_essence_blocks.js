// Fixture di test di Spectral Ascension (nostro, non è contenuto di ATM10): con -Patm, senza libs/atm/kubejs, sostituisce
// lo startup script di ATM10 (CustomAdditions.js, non scaricabile per intero: registra item di altre mod). Registra solo i 4
// blocchi kubejs:*_essence_block che lo script delle leghe di ATM10 (atm_alloys.js, scaricato da build.gradle) usa nelle
// sue ricette: senza, KubeJS scrive errori di ricetta nel log a ogni reload e tools/check_log.py li segnala.
StartupEvents.registry('block', event => {
    for (const element of ['air', 'earth', 'fire', 'water']) {
        event.create(element + '_essence_block');
    }
});
