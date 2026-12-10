#!/usr/bin/env bash
# Scaffolding de un caso de uso + su test, siguiendo docs/harness/templates/.
#
#   bash tools/harness/new-usecase.sh AddMovieToFavorites

set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT"

NAME="${1:-}"
if [ -z "$NAME" ]; then
  echo "Uso: bash tools/harness/new-usecase.sh <NombreEnPascalCase>"
  exit 2
fi
if ! echo "$NAME" | grep -qE '^[A-Z][A-Za-z0-9]*$'; then
  echo "El nombre debe ir en PascalCase (p. ej. AddMovieToFavorites)."
  exit 2
fi

MAIN="usecases/src/main/java/com/juanpineda/usecases/${NAME}.kt"
TEST="usecases/src/test/java/com/juanpineda/usecases/${NAME}Test.kt"
VAR="$(echo "${NAME:0:1}" | tr '[:upper:]' '[:lower:]')${NAME:1}"

[ -e "$MAIN" ] && { echo "Ya existe: $MAIN"; exit 1; }
[ -e "$TEST" ] && { echo "Ya existe: $TEST"; exit 1; }

cat > "$MAIN" <<EOF
package com.juanpineda.usecases

import com.juanpineda.data.repository.MoviesRepository
import com.juanpineda.domain.Movie

/**
 * TODO: una frase describiendo qué acción representa este caso de uso.
 */
class ${NAME}(private val moviesRepository: MoviesRepository) {
    suspend operator fun invoke(movie: Movie): Movie =
        TODO("llamar al método correspondiente de MoviesRepository")
}
EOF

cat > "$TEST" <<EOF
package com.juanpineda.usecases

import com.juanpineda.data.repository.MoviesRepository
import com.juanpineda.mymovies.testshared.mockedMovie
import com.nhaarman.mockitokotlin2.verify
import com.nhaarman.mockitokotlin2.whenever
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner

@RunWith(MockitoJUnitRunner::class)
class ${NAME}Test {

    @Mock
    lateinit var moviesRepository: MoviesRepository

    private lateinit var ${VAR}: ${NAME}

    @Before
    fun setUp() {
        ${VAR} = ${NAME}(moviesRepository)
    }

    @Test
    fun \`invoke delegates on the repository\`() = runBlocking {
        val movie = mockedMovie.copy(id = 1)
        // whenever(moviesRepository.<metodo>(movie)).thenReturn(movie)

        ${VAR}(movie)

        // verify(moviesRepository).<metodo>(movie)
    }
}
EOF

echo "Creados:"
echo "  $MAIN"
echo "  $TEST"
echo
echo "Siguientes pasos:"
echo "  1. Añadir el método a MoviesRepository (docs/harness/templates/repository-method.md)"
echo "  2. Registrarlo en app/src/main/java/com/juanpineda/mymovies/di.kt"
echo "  3. Añadir la fila a docs/harness/30-api-catalog.md"
echo "  4. bash tools/harness/validate.sh"
