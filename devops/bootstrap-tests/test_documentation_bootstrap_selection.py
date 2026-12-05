"""Integration check for the documentation schema vocabulary."""
from pathlib import Path
import sys
BOOTSTRAP = Path(__file__).resolve().parents[1] / "bootstrap"
sys.path.insert(0, str(BOOTSTRAP))
import generate_sources as codegen

def test_real_documentation_vocabulary_is_not_generated_input():
    """Regression for Algites' metadata-only algites-documentation_1.xsd."""
    repository = BOOTSTRAP.parents[1]
    assert codegen._xsd_is_scalar_vocabulary(
        repository / 'documentation/intf/src/product/xmldefs/eu/algites/lib/common/'
        'documentation/algites-documentation_1.xsd')
    assert all(artifact.relative_to(repository).as_posix() != 'documentation/intf'
               for artifact, branch in codegen._applicable_artifacts(repository, repository))
