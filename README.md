# Spyn - Android Spinner App

A smooth, physics-based spinner application with particle effects, sound feedback, and haptic responses. Built with modern Android architecture using Kotlin, DataStore, and MaterialComponents theming.

## Features

- **Realistic Physics Simulation**: Velocity-based spinning with configurable friction and decay
- **Particle Trail Effects**: Hardware-accelerated particle system with customizable colors
- **Sound Engine**: SoundPool for short effects, MediaPlayer for ambient loops
- **Haptic Feedback**: Gentle vibration patterns for spin start/stop events
- **Progress Tracking**: DataStore-based persistence with daily streaks and asset unlocking
- **Settings System**: Modern PreferenceFragmentCompat with real-time updates
- **Theme Support**: Material Design 3 with automatic light/dark mode switching
- **Multiple Spinner Designs**: Unlockable designs (ZenLotus, MetalMandala, GalaxyDisk)

## Building & Running

### Prerequisites
- Android Studio Arctic Fox (2020.3.1) or later
- Android SDK API 21+ (minimum) / API 34+ (target)
- Kotlin 1.9.0+
- Gradle 8.0+

### Setup Instructions

1. **Clone the repository**
   ```bash
   git clone https://github.com/your-username/spyn.git
   cd spyn
   ```

2. **Open in Android Studio**
   - Launch Android Studio
   - Select "Open an Existing Project"
   - Navigate to the cloned `spyn` directory
   - Click "OK" and wait for Gradle sync

3. **Add Sound Assets** (see [Sound Assets](#sound-assets) section below)

4. **Build and Run**
   - Connect an Android device or start an emulator
   - Click the "Run" button (▶️) or press `Shift+F10`
   - Select your target device

### Dependencies
The project uses these key libraries:
- **AndroidX**: Core, AppCompat, Lifecycle, DataStore
- **Material Components**: UI theming and components
- **Kotlin Coroutines**: Asynchronous programming
- **Preferences**: Settings management
- **JUnit & AndroidX Test**: Unit and instrumentation testing

## Asset Management

### Sound Assets
Place audio files in `app/src/main/res/raw/`:

```
app/
├── src/main/res/raw/
│   ├── whoosh1.wav      # Short whoosh sound for spinning
│   ├── chime1.wav       # Short chime sound for stops
│   └── ambient_loop.mp3 # Long ambient background loop
```

**File Requirements:**
- **Short effects**: WAV format, 16-bit, 44.1kHz, mono, < 2 seconds
- **Ambient loop**: MP3 format, 128-320 kbps, stereo, seamless loop
- Keep files small for mobile optimization

### Spinner Drawables
Place spinner graphics and related drawables in `app/src/main/res/drawable/`:

```
app/
├── src/main/res/drawable/
│   ├── ic_spinner_aura.xml     # Layered aura glow effect (auto-generated)
│   ├── ic_settings_24.xml      # Settings gear icon
│   ├── ic_volume_up_24.xml     # Sound preference icon
│   ├── ic_vibration_24.xml     # Haptics preference icon
│   └── spinner_designs/        # Custom spinner images
│       ├── zen_lotus.png
│       ├── metal_mandala.png
│       └── galaxy_disk.png
```

**Design Guidelines:**
- **Spinner images**: PNG format, 256x256dp minimum, transparent background
- **Icons**: Vector XML preferred, 24dp standard size
- **Aura effects**: Use provided `ic_spinner_aura.xml` or create custom layer-list drawables

## Physics Tuning

### Core Physics Constants
Located in `SpinnerActivity.kt` (lines 35-40):

```kotlin
// Physics constants - tunable for different feels
private val FRICTION_FACTOR = 0.985f        // Friction decay per second
private val STOP_THRESHOLD = 5f             // Angular velocity threshold to stop
private val VELOCITY_TO_ANGULAR_SCALE = 0.08f // px/sec to degrees/sec conversion
private val MIN_FLING_VELOCITY = 100f       // Minimum velocity threshold
```

### Tuning Guide

**For a "dreamy" feel (longer spinning):**
- Increase `FRICTION_FACTOR` to `0.995f` (less friction)
- Decrease `STOP_THRESHOLD` to `2f` (spin longer before stopping)

**For more responsive feel (quicker stops):**
- Decrease `FRICTION_FACTOR` to `0.975f` (more friction)
- Increase `STOP_THRESHOLD` to `10f` (stop sooner)

**Sensitivity adjustments:**
- Increase `VELOCITY_TO_ANGULAR_SCALE` for more sensitive spinning
- Decrease for less sensitive spinning
- Typical range: `0.05f` to `0.15f`

### Particle System Tuning
Located in `ParticleView.kt` (lines 23-28):

```kotlin
private val MAX_PARTICLES = 60              // Maximum particles for performance
private val PARTICLE_LIFETIME = 1.5f        // Lifetime in seconds
private val PARTICLE_SPEED = 50f            // Base outward movement speed
private val SPAWN_RATE_MULTIPLIER = 0.02f   // Particles per degree of rotation
```

### Haptic Feedback Tuning
Located in `HapticsHelper.kt` (lines 21-26):

```kotlin
private const val SHORT_VIBRATION_DURATION = 50L    // Short feedback duration
private val START_STOP_PATTERN = longArrayOf(0, 40, 60, 30)  // Start/stop pattern
private val START_STOP_AMPLITUDES = intArrayOf(0, 120, 0, 80) // Vibration intensities
```

## Architecture

### Project Structure
```
app/src/main/java/com/kasamoke/spyn/
├── SpinnerActivity.kt          # Main activity with physics simulation
├── ParticleView.kt            # Custom view for particle effects
├── SoundManager.kt            # Audio system (SoundPool + MediaPlayer)
├── HapticsHelper.kt           # Vibration and haptic feedback
├── PreferencesManager.kt      # DataStore preferences handling
├── ProgressManager.kt         # Progress tracking and asset unlocking
└── SettingsActivity.kt        # Settings screen with PreferenceFragment
```

### Key Classes

- **SpinnerActivity**: Main activity handling touch input, physics simulation, and Choreographer-based animation
- **ParticleView**: Hardware-accelerated custom view with efficient particle pooling
- **SoundManager**: Manages short sound effects via SoundPool and ambient loops via MediaPlayer
- **HapticsHelper**: Cross-API vibration handling with user preferences
- **PreferencesManager**: Modern DataStore-based settings with Flow observation
- **ProgressManager**: Spin tracking, daily streaks, and design unlocking system

## Testing

### Running Tests
```bash
# Unit tests (pure logic)
./gradlew test

# Instrumentation tests (Android components)
./gradlew connectedAndroidTest
```

### Test Files
- `VelocityMappingTest.kt`: Physics calculations and velocity mapping
- `ProgressManagerTest.kt`: DataStore persistence and streak logic

## Git Workflow

### Branching Strategy

```
main                    # Production-ready releases
├── dev                # Integration branch for features
├── feature/physics    # Physics simulation improvements
├── feature/ui         # User interface enhancements
├── feature/audio      # Sound system features
└── hotfix/critical    # Critical production fixes
```

### Branch Usage

**main**: Stable, production-ready code only
- Direct commits prohibited
- Only accepts merges from `dev` or `hotfix/` branches
- Tagged releases (v1.0.0, v1.1.0, etc.)

**dev**: Integration branch for active development
- All feature branches merge here first
- Continuous integration testing
- Regular merges to `main` for releases

**feature/**: Feature development branches
- Branch from `dev`: `git checkout -b feature/particle-effects dev`
- Merge back to `dev` via pull request
- Delete after successful merge

**hotfix/**: Critical production fixes
- Branch from `main`: `git checkout -b hotfix/crash-fix main`
- Merge to both `main` and `dev`
- For urgent production issues only

### Commit Convention
```
feat: add haptic feedback system
fix: resolve particle memory leak
docs: update README with physics tuning
test: add velocity mapping unit tests
refactor: extract sound management class
```

## Configuration

### Build Variants
- **debug**: Development builds with logging
- **release**: Production builds with ProGuard/R8 optimization

### Gradle Configuration
Key settings in `app/build.gradle.kts`:
- `minSdk 21` (Android 5.0+)
- `targetSdk 34` (Android 14)
- `compileSdk 34`

## Troubleshooting

### Common Issues

**Build Errors:**
- Ensure all dependencies are synced: `./gradlew --refresh-dependencies`
- Clean and rebuild: `Build > Clean Project`, then `Build > Rebuild Project`

**Audio Not Playing:**
- Verify sound files exist in `res/raw/` with correct names
- Check device volume and mute settings
- Enable sound in app settings

**Particles Not Showing:**
- Ensure hardware acceleration is enabled
- Check particles setting in app preferences
- Verify theme colors are properly configured

**Physics Feels Wrong:**
- Adjust constants in `SpinnerActivity.kt` (see [Physics Tuning](#physics-tuning))
- Test on physical device (emulator physics may differ)

## Contributing

1. Fork the repository
2. Create feature branch: `git checkout -b feature/amazing-feature dev`
3. Commit changes: `git commit -m 'feat: add amazing feature'`
4. Push to branch: `git push origin feature/amazing-feature`
5. Open Pull Request to `dev` branch

## License

This project is licensed under the MIT License - see the LICENSE file for details.

## Acknowledgments

- Material Design 3 guidelines and components
- Android Jetpack libraries and best practices
- Physics simulation inspired by real-world friction models
