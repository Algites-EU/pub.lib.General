"""The bootstrap Gradle invocations share the same explicit execution policy."""
import importlib.util
from pathlib import Path
import pytest

ROOT = Path(__file__).resolve().parents[1] / 'bootstrap'

@pytest.mark.parametrize('script', ['bootstrap-maven-stage.py', 'workspace-verification.py'])
def test_gradle_flags(script):
    spec = importlib.util.spec_from_file_location('bootstrap_gradle_policy', ROOT / script)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    assert module.gradle_flags({}) == ['--daemon']
    assert module.gradle_flags({'MODUSTRO_BOOTSTRAP_REFRESH_DEPENDENCIES': '1'}) == [
        '--daemon', '--refresh-dependencies']
    assert module.gradle_flags({'MODUSTRO_BOOTSTRAP_GRADLE_DAEMON': '0'}) == ['--no-daemon']
    with pytest.raises(ValueError):
        module.gradle_flags({'MODUSTRO_BOOTSTRAP_GRADLE_DAEMON': 'invalid'})
