# Sound Files Directory

Place your sound files here:

## Required Files:
- **whoosh1.wav** - Short whoosh sound for spinning effects
- **chime1.wav** - Short chime sound for stops/impacts  
- **ambient_loop.mp3** - Long ambient background loop (rain, tibetan bowl, etc.)

## File Format Recommendations:
- **Short effects (whoosh, chime)**: WAV format, 16-bit, 44.1kHz, mono, < 2 seconds
- **Ambient loop**: MP3 format, 128-320 kbps, stereo, seamless loop

## Audio Guidelines:
- Keep file sizes small for mobile optimization
- Ensure ambient loop has seamless start/end for continuous playback
- Test playback rates (0.7x to 1.6x) for whoosh sounds to ensure quality

## Android Notes:
- Files in res/raw are automatically included in APK
- No additional permissions needed for bundled audio files
- SoundPool handles WAV efficiently, MediaPlayer handles MP3 well
