Global ResizeQuad%, ResizeTexture%

Global SMALLEST_POWER_TWO#
Global SMALLEST_POWER_TWO_HALF#

Global GammaEffect%

Global PostEffectQuad%, QuadCamera%, PostEffect%

Global ScreenTexture%

Function InitFastResize%()
	ResizeTexture = CreateTexture(SMALLEST_POWER_TWO, SMALLEST_POWER_TWO, 1 + 2 + 256 + 1024)
	InitPostProcess()
End Function

Function InitPostProcess%()
    ScreenTexture = CreateTexture(opt\GraphicWidth, opt\GraphicHeight, 1 + 1024)
	
	GammaEffect = LoadEffect("GFX\Shaders\Gamma.fx")
	
    SetEffectVector(GammaEffect, "ScreenSize", GraphicWidthFloat, GraphicHeightFloat, 0, 0)
	
    PostEffectQuad = CreateFullscreenQuad()
    EntityOrder(PostEffectQuad, 10000000)
    EntityBlend(PostEffectQuad, 1)
    HideEntity(PostEffectQuad)
	
    QuadCamera = CreateCamera()
    CameraProjMode(QuadCamera, 2)
    CameraZoom(QuadCamera, 0.1)
    CameraClsMode(QuadCamera, 0, 0)
    CameraRange(QuadCamera, 0.1, 1.5)
    MoveEntity(QuadCamera, 0, 0, 10000)
    HideEntity(QuadCamera)
	
    Local Aspect# = GraphicWidthFloat / GraphicHeightFloat
    Local ScaleX# = 1.0
    Local ScaleY# = 1.0 / Aspect
	
    ScaleEntity(PostEffectQuad, ScaleX, ScaleY, 1.0)
    PositionEntity(PostEffectQuad, -0.001, 0, 1.0001)
	
    CameraViewport(QuadCamera, 0, 0, opt\GraphicWidth, opt\GraphicHeight)
	
    PostEffect = 0
End Function

Function CreateFullscreenQuad%(Parent% = 0)
    Local Quad% = CreateMesh(Parent)
    Local SF% = CreateSurface(Quad)
    AddVertex(SF, -1.0, 1.0, 0.0, 0.0, 0.0)
    AddVertex(SF, 1.0, 1.0, 0.0, 1.0, 0.0)
    AddVertex(SF, -1.0, -1.0, 0.0, 0.0, 1.0)
    AddVertex(SF, 1.0, -1.0, 0.0, 1.0, 1.0)
    AddTriangle(SF, 0, 1, 2)
    AddTriangle(SF, 3, 2, 1)
    UpdateNormals(Quad)
    EntityFX(Quad, 1 + 32)
    Return Quad
End Function

Function RenderEffectQuad%(Effect%, Buffer%, Technique$, Blend% = 0)
    CopyRect(0, 0, opt\GraphicWidth, opt\GraphicHeight, 0, 0, BackBuffer(), TextureBuffer(ScreenTexture))
	
    SetEffectTexture(Effect, "SceneTex", ScreenTexture)
	
    SetQuadEffect(Effect)
    ShowEntity(PostEffectQuad)
    EntityBlend(PostEffectQuad, Blend)
	
    SetBuffer(Buffer)
	
    CameraViewport(QuadCamera, 0, 0, opt\GraphicWidth, opt\GraphicHeight)
    RenderEntity(PostEffectQuad, QuadCamera)
	
    HideEntity(PostEffectQuad)
End Function

Function SetQuadEffect%(Effect%)
	If PostEffect = Effect Then Return
	SetEntityEffect(PostEffectQuad, Effect)
	PostEffect = Effect
End Function

Function ProcessGammaEffect%(Gamma#)
    SetEffectFloat(GammaEffect, "gammaValue", Lerp(Gamma, 1.0, 0.3))
    RenderEffectQuad(GammaEffect, BackBuffer(), "Main")
End Function

Function UpdatePostProcess%()
	If opt\ScreenGamma <> 1.0 Then ProcessGammaEffect(opt\ScreenGamma / 1.4)
	AntiAlias(opt\AntiAliasing)
End Function

Function CreateQuad%()
	Local Quad% = CreateMesh()
	Local SF% = CreateSurface(Quad)
	Local v0% = AddVertex(SF, -1.0, 1.0, 0.0, 0.0, 0.0)
	Local v1% = AddVertex(SF, 1.0, 1.0, 0.0, 1.0, 0.0)
	Local v2% = AddVertex(SF, 1.0, -1.0, 0.0, 1.0, 1.0)
	Local v3% = AddVertex(SF, -1.0, -1.0, 0.0, 0.0, 1.0)
	
	AddTriangle(SF, v0, v1, v2)
	AddTriangle(SF, v0, v2, v3)
	UpdateNormals(Quad)
	Return(Quad)
End Function

Function Graphics3DEx%(Width%, Height%, Depth% = 32, Mode% = 2)
	SetGfxDriver(opt\GFXDriver)
	Graphics3D(Width, Height, Depth, Mode)
	TextureFilter("", 8192) ; ~ This turns on Anisotropic filtering for textures
	;GpuSkinning(True)
	SMALLEST_POWER_TWO = 512.0
	While SMALLEST_POWER_TWO < Width Lor SMALLEST_POWER_TWO < Height
		SMALLEST_POWER_TWO = SMALLEST_POWER_TWO * 2.0
	Wend
	SMALLEST_POWER_TWO_HALF = SMALLEST_POWER_TWO / 2.0
	InitFastResize()
End Function

Function ScaleImageEx%(SrcImage%, ScaleX#, ScaleY#)
	; ~ Scale image and return
	ScaleImageFast(SrcImage, ScaleX, ScaleY)
	Return(SrcImage)
End Function

Function ResizeImageEx%(SrcImage%, ScaleX#, ScaleY#)
	; ~ Get the width and height of the source image
	Local SrcWidth# = ImageWidth(SrcImage)
	Local SrcHeight# = ImageHeight(SrcImage)
	
	; ~ Calculate the width and height of the dest image, or the scale
	Local DestWidth# = SrcWidth * ScaleX
	Local DestHeight# = SrcHeight * ScaleY
	
	; ~ Resize the image and return
	ResizeImageFast(SrcImage, DestWidth, DestHeight)
	Return(SrcImage)
End Function

Global CurrTrisAmount%

Function RenderWorldEx%(Tween#)
	CameraProjMode(ArkBlurCam, 0)
	CameraProjMode(Camera, 1)
	CameraViewport(Camera, 0, 0, opt\GraphicWidth, opt\GraphicHeight)
	If (Not wi\IsNVGBlinking) Then RenderWorld(Tween)
	
	CurrTrisAmount = TrisRendered()
	
	UpdatePostProcess()
	
	CameraProjMode(ArkBlurCam, 2)
	CameraProjMode(Camera, 0)
	If (Not wi\IsNVGBlinking) Then RenderWorld(Tween)
	CameraProjMode(ArkBlurCam, 0)
End Function

Global ArkBlurImage%, ArkBlurTexture%
Global ArkBlurCam%

Function CreateBlurImage%()
	; ~ Create blur Camera
	Local Cam% = CreateCamera()
	
	CameraProjMode(Cam, 2)
	CameraZoom(Cam, 0.1)
	CameraClsMode(Cam, 0, 0)
	CameraRange(Cam, 0.1, 1.5)
	MoveEntity(Cam, 0.0, 0.0, 10000.0)
	CameraProjMode(Cam, 0)
	ArkBlurCam = Cam
	
	CameraViewport(Cam, 0, 0, opt\GraphicWidth, opt\GraphicHeight)
	
	; ~ Create sprite
	Local SPR% = CreateMesh(Cam)
	Local SF% = CreateSurface(SPR)
	
	AddVertex(SF, -1.0, 1.0, 0.0, 0.0, 0.0)
	AddVertex(SF, 1.0, 1.0, 0.0, 1.0, 0.0)
	AddVertex(SF, -1.0, -1.0, 0.0, 0.0, 1.0)
	AddVertex(SF, 1.0, -1.0, 0.0, 1.0, 1.0)
	AddTriangle(SF, 0, 1, 2)
	AddTriangle(SF, 3, 2, 1)
	EntityFX(SPR, 17)
	ScaleEntity(SPR, SMALLEST_POWER_TWO / GraphicWidthFloat, SMALLEST_POWER_TWO / GraphicWidthFloat, 1.0)
	PositionEntity(SPR, 0.0, 0.0, 1.0001)
	EntityOrder(SPR, -100000)
	EntityBlend(SPR, 1)
	ArkBlurImage = SPR
	
	; ~ Create blur texture
	ArkBlurTexture = CreateTextureUsingCacheSystem(SMALLEST_POWER_TWO, SMALLEST_POWER_TWO, 1 + 256)
	EntityTexture(SPR, ArkBlurTexture)
End Function

Function RenderBlur%(Power#)
	EntityAlpha(ArkBlurImage, Power)
	CopyRect(0, 0, opt\GraphicWidth, opt\GraphicHeight, SMALLEST_POWER_TWO_HALF - mo\Viewport_Center_X, SMALLEST_POWER_TWO_HALF - mo\Viewport_Center_Y, BackBuffer(), TextureBuffer(ArkBlurTexture))
End Function

Function FreeBlur%()
	ArkBlurTexture = 0
	FreeEntity(ArkBlurImage) : ArkBlurImage = 0
	FreeEntity(ArkBlurCam) : ArkBlurCam = 0
End Function

Function PlayMovie%(MoviePath$)
	If (Not opt\PlayStartup) Then Return
	HidePointer()
	
	Local ScaledGraphicHeight%
	; ~ The aspect ratio to target
	Local TargetAspectRatio# = 16.0 / 9.0
	; ~ Calculate the target height based on the screen's aspect ratio
	Local Ratio# = GraphicWidthFloat / GraphicHeightFloat
	
	If Ratio > TargetAspectRatio
		ScaledGraphicHeight = opt\GraphicHeight
	Else
		ScaledGraphicHeight = Int(opt\GraphicWidth / TargetAspectRatio)
	EndIf
	
	Local MovieFile$ = "GFX\Menu\" + MoviePath
	Local Movie% = OpenMovie_Strict(MovieFile + ".webm")
	Local SplashScreenAudio% = StreamSound_Strict(MovieFile + ".ogg", opt\SFXVolume * opt\MasterVolume)
	
	Repeat
		Cls()
		DrawMovie(Movie, 0, (mo\Viewport_Center_Y - ScaledGraphicHeight / 2), opt\GraphicWidth, ScaledGraphicHeight)
		RenderLoadingText(mo\Viewport_Center_X, opt\GraphicHeight - (35 * MenuScale), GetLocalString("menu", "anykey"), True, True)
		Flip(True)
		
		Local Close% = False
		
		If GetKey() <> 0 Lor MouseHit(1) Lor (Not IsStreamPlaying_Strict(SplashScreenAudio))
			ResetLoadingTextColor()
			StopStream_Strict(SplashScreenAudio) : SplashScreenAudio = 0
			CloseMovie(Movie) : Movie = 0
			Close = True
		EndIf
	Until Close
	
	Cls()
	Flip()
	ShowPointer()
End Function

Function PlayStartupVideos%()
	Local i%
	Local MovieFile$
	
	For i = 0 To 3
		Select i
			Case 0
				;[Block]
				MovieFile = "startup_Undertow"
				;[End Block]
			Case 1
				;[Block]
				MovieFile = "startup_TSS"
				;[End Block]
			Case 2
				;[Block]
				MovieFile = "startup_UET"
				;[End Block]
			Case 3
				;[Block]
				MovieFile = "startup_Warning"
				;[End Block]
		End Select
		PlayMovie(MovieFile)
	Next
End Function

Global ScreenshotCount% = 1
Global ScreenshotCooldown%

While FileType("Screenshots\Screenshot" + ScreenshotCount + ".png") = 1
	ScreenshotCount = ScreenshotCount + 1
Wend

Function GetScreenshot%()
	If ScreenshotCooldown > MilliSecs() Then Return
	
	If FileType("Screenshots\") <> 2 Then CreateDir("Screenshots")
	
	Local x%, y%
	
	Local Bank% = CreateBank(opt\GraphicWidth * opt\GraphicHeight * 3)
	Local BufferBack% = BackBuffer()
	
	LockBuffer(BufferBack)
	For x = 0 To opt\GraphicWidth - 1
		For y = 0 To opt\GraphicHeight - 1
			Local Pixel% = ReadPixelFast(x, y, BufferBack)
			Local TempY% = (y * (opt\GraphicWidth * 3)) + (x * 3)
			
			PokeByte(Bank, TempY, ReadPixelColor(Pixel, 0))
			PokeByte(Bank, TempY + 1, ReadPixelColor(Pixel, 8))
			PokeByte(Bank, TempY + 2, ReadPixelColor(Pixel, 16))
		Next
	Next
	UnlockBuffer(BufferBack)
	
	Local fiBuffer% = FI_ConvertFromRawBits(Bank, opt\GraphicWidth, opt\GraphicHeight, opt\GraphicWidth * 3, 24, $FF0000, $00FF00, $0000FF, True)
	
	FI_Save(13, fiBuffer, "Screenshots\Screenshot" + ScreenshotCount + ".png", 0)
	FI_Unload(fiBuffer) : fiBuffer = 0
	FreeBank(Bank) : Bank = 0
	If (Not MainMenuOpen) Then CreateHintMsg(GetLocalString("msg", "screenshot"))
	PlaySound_Strict(LoadTempSound("SFX\General\Screenshot.ogg"))
	ScreenshotCount = ScreenshotCount + 1
	
	ScreenshotCooldown = MilliSecs() + 1000
End Function

Global TextOffset% = 0

Function SetFontEx%(Font%)
	Local FontName$ = "Default"
	
	Select Font
		Case fo\FontID[Font_Default]
			;[Block]
			FontName = "Default"
			;[End Block]
		Case fo\FontID[Font_Default_Big]
			;[Block]
			FontName = "Default_Big"
			;[End Block]
		Case fo\FontID[Font_Digital]
			;[Block]
			FontName = "Digital"
			;[End Block]
		Case fo\FontID[Font_Digital_Big]
			;[Block]
			FontName = "Digital_Big"
			;[End Block]
		Case fo\FontID[Font_Journal]
			;[Block]
			FontName = "Journal"
			;[End Block]
		Case fo\FontID[Font_Console]
			;[Block]
			FontName = "Console"
			;[End Block]
		Case fo\FontID[Font_Credits]
			;[Block]
			FontName = "Credits"
			;[End Block]
		Case fo\FontID[Font_Credits_Big]
			;[Block]
			FontName = "Credits_Big"
			;[End Block]
	End Select
	TextOffset = Int(GetFileLocalString(FontsFile, FontName, "Offset"))
	SetFont(Font)
End Function

Function TextEx%(x%, y%, Txt$, AlignX% = False, AlignY% = False)
	Text(x, y + TextOffset, Txt, AlignX, AlignY)
End Function
