package com.medleaf.journal.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.medleaf.journal.data.Review
import kotlin.math.*

internal data class Note(val name:String, val scent:String, val clue:String, val tint:Color)
internal val atlas = listOf(
    Note("Limonene","Citrus · zest","Think of the oil released when you twist an orange peel. Compare that sharp top note with the sweeter scent of the fruit.",Color(0xffffc354)),
    Note("Myrcene","Earth · musk · fruit","Look for a ripe fruit note over an earthy base. A single aroma can have both fresh and deeper, musky aspects.",Color(0xffb7d67d)),
    Note("Caryophyllene","Pepper · clove","Think of freshly cracked black pepper. The smell of a spice and the physical sensation of heat are different things.",Color(0xffff956e)),
    Note("Pinene","Pine · resin","Picture a crushed pine needle. Alpha and beta pinene are distinct molecules. A label that just says pinene leaves the form unspecified.",Color(0xff64d8af)),
    Note("Linalool","Floral · lavender","Compare a soft lavender note with the brighter floral edge of citrus blossom. Other compounds can also smell floral.",Color(0xffc7a4ff)),
    Note("Humulene","Woody · earthy","Think of dry hops or a woody herbal note. Alpha-humulene is also called alpha-caryophyllene, distinct from beta-caryophyllene.",Color(0xffcca978)),
    Note("Terpinolene","Herbs · flowers · citrus","Look for a mix of fresh herbs and citrus blossom. Terpinolene and terpineol are different compounds despite their similar names.",Color(0xff81cdff)),
    Note("Ocimene","Sweet · green · fruity","Try separating a light herbal smell from the fruit sweetness around it. Several forms of ocimene exist.",Color(0xffaada85)),
    Note("Nerolidol","Wood · citrus","Look for a soft woody base with a lighter citrus edge. A citrus note alone cannot identify limonene.",Color(0xffeca982)),
    Note("Bisabolol","Sweet · floral","Think of a delicate floral scent like chamomile. Alpha-bisabolol and linalool can both contribute floral notes.",Color(0xffffaec8))
)
internal fun noteFor(name:String):Note? {
    val key=name.lowercase().trim().replace("α","alpha").replace("β","beta").replace("-","").replace(" ","")
    if(key=="alphacaryophyllene") return atlas.first { it.name=="Humulene" }
    return atlas.firstOrNull { key==it.name.lowercase() || key=="beta"+it.name.lowercase() || key=="alpha"+it.name.lowercase() || key=="dlimonene" && it.name=="Limonene" }
}
internal fun Review.unitCost():Double? {
    val grams=packSizeGrams ?: return null
    val price=pricePaid ?: return null
    return (price/grams).takeIf { grams>0 && price>=0 && it.isFinite() }
}
internal fun String.foldSearch()=java.text.Normalizer.normalize(lowercase(),java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"),"")
internal fun Review.matchesQuery(query:String, notes:List<String>):Boolean {
    if(query.isBlank()) return true
    val haystack=listOf(strainName,brand,cultivator,batchNumber,aroma,flavour,thoughts,helpedSymptoms,effects,sideEffects,notes.joinToString(" ")).joinToString(" ").foldSearch()
    return query.foldSearch().trim().split(Regex("\\s+")).all { it in haystack }
}

// A layered guilloche rosette. Geometry is decorative, never a concentration scale.
@Composable internal fun Rosette(seed:String, tint:Color, modifier:Modifier) {
    val hash=seed.hashCode().ushr(1)
    val paths=remember(hash) {
        val lobes=5+hash%5
        List(24) { j ->
            Path().apply {
                for(i in 0..240){
                    val a=i*PI/120
                    val r=(.15+j*.028)*(1+.19*cos(lobes*a-j*.115)+.04*sin(3*a+hash%9))
                    val x=(r*cos(a)).toFloat()
                    val y=(r*sin(a)).toFloat()
                    if(i==0) moveTo(x,y) else lineTo(x,y)
                }
                close()
            }
        }
    }
    Canvas(modifier) {
        val radius=size.minDimension*.49f
        drawCircle(Brush.radialGradient(listOf(tint.copy(.28f),Color.Transparent),center,radius),radius)
        drawContext.canvas.save()
        drawContext.canvas.translate(center.x,center.y)
        drawContext.canvas.scale(radius,radius)
        paths.forEachIndexed { i,p -> drawPath(path=p,color=lerp(tint,Color.White,i/52f).copy(alpha=.88f-i*.018f),style=Stroke(.006f)) }
        drawContext.canvas.restore()
        drawCircle(tint,radius*.044f)
    }
}
@Composable internal fun Cover(seed:String,tint:Color,modifier:Modifier,content:@Composable ColumnScope.()->Unit){
    Box(modifier.background(Brush.linearGradient(listOf(Color(0xff081b21),lerp(Color(0xff091520),tint,.24f))))){
        Rosette(seed,tint,Modifier.matchParentSize().wrapContentSize(Alignment.CenterEnd,unbounded=true).size(156.dp))
        Column(Modifier.fillMaxWidth(.65f).background(Brush.horizontalGradient(listOf(Color(0xff081b21),Color(0xee081b21),Color.Transparent))).padding(start=16.dp,top=15.dp,bottom=15.dp,end=16.dp),verticalArrangement=Arrangement.spacedBy(5.dp),content=content)
    }
}
@Composable internal fun Dashboard(reviews:List<Review>,open:()->Unit){
    Surface(onClick=open,shape=RoundedCornerShape(22.dp),modifier=Modifier.fillMaxWidth()){
        Cover("Terpfolio",Color(0xff75e6bb),Modifier.fillMaxWidth()){
            Text("MY REVIEWS",fontSize=11.sp,letterSpacing=2.sp,fontWeight=FontWeight.Bold,color=Color(0xff86edc6))
            Text("${reviews.size} reviews",style=MaterialTheme.typography.headlineSmall,color=Color.White)
            Text("${reviews.map { it.strainName.foldSearch() }.distinct().size} strains  ·  ${reviews.count { it.isFavourite }} favourites",color=Color(0xffc4d7d5),fontSize=12.sp)
            Text("Profile & aroma guide  ›",fontWeight=FontWeight.SemiBold,color=Color(0xffffd48c),fontSize=14.sp)
        }
    }
}
@Composable internal fun AromaGuide(onTerp:(String)->Unit){
    var query by remember { mutableStateOf("") }
    val found=atlas.filter { query.trim().lowercase() in (it.name+" "+it.scent+" "+it.clue).lowercase() }
    Column(verticalArrangement=Arrangement.spacedBy(9.dp)){
        Text("Aroma guide",style=MaterialTheme.typography.titleLarge)
        OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("Try pepper, pine or citrus")})
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(10.dp)){
            if(found.isEmpty()) Text("No aroma matches. Try a broader term.")
            found.forEach { n ->
                Surface(onClick={onTerp(n.name)},shape=RoundedCornerShape(18.dp),color=Color(0xff102329)){
                    Column(Modifier.width(165.dp).padding(12.dp)){
                        Rosette(n.name,n.tint,Modifier.size(86.dp))
                        Text(n.name,color=n.tint,fontWeight=FontWeight.Bold)
                        Text(n.scent,color=Color.White,fontSize=12.sp,lineHeight=16.sp)
                    }
                }
            }
        }
    }
}
@Composable internal fun AromaDetail(name:String){
    val n=noteFor(name)
    if(n==null) Text("No verified aroma entry for this name yet.") else {
        Surface(shape=RoundedCornerShape(18.dp)){
            Cover(n.name,n.tint,Modifier.fillMaxWidth()){
                Text("AROMA",letterSpacing=2.sp,color=n.tint,fontSize=11.sp)
                Text(n.scent,style=MaterialTheme.typography.titleLarge,color=Color.White)
            }
        }
        Text(n.clue)
        Text("These are scent cues. Only analysis of the batch can establish which compounds are present and in what amounts.",style=MaterialTheme.typography.bodySmall)
        val uri=androidx.compose.ui.platform.LocalUriHandler.current
        TextButton(onClick={runCatching { uri.openUri("https://pmc.ncbi.nlm.nih.gov/articles/PMC12251074/") }}){Text("Read the aroma research  ↗")}
    }
}
@Composable internal fun ScoreBands(review:Review){
    val values=listOf("Effect" to review.effectiveness,"Flavour" to review.flavourRating,"Looks" to review.appearanceRating,"Value" to review.valueRating)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
        values.forEachIndexed { i,(label,v) ->
            Column(Modifier.weight(1f)){
                Text(label,style=MaterialTheme.typography.labelSmall)
                Text("$v/10",fontWeight=FontWeight.Bold,fontSize=13.sp)
                Box(Modifier.fillMaxWidth().height(4.dp).background(MaterialTheme.colorScheme.outlineVariant)){
                    Box(Modifier.fillMaxWidth(v.coerceIn(0,10)/10f).fillMaxHeight().background(if(i%2==0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary))
                }
            }
        }
    }
}
