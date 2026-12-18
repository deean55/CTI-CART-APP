package com.example.cti_cart.data

import android.net.Uri
import android.util.Log
import com.example.cti_cart.model.CompanyDetails
import com.example.cti_cart.model.Certificate
import com.example.cti_cart.data.model.RFQ
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import java.util.UUID

object FirebaseRepository {

    // -------------------- INIT --------------------

    val auth: FirebaseAuth = FirebaseAuth.getInstance()
    val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()

    // -------------------- GET USER ROLE --------------------

    fun getUserRole(
        uid: String,
        onResult: (String) -> Unit
    ) {
        firestore.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener {
                val role = it.getString("role") ?: ""
                onResult(role)
            }
            .addOnFailureListener {
                it.printStackTrace()
                onResult("")
            }
    }


    // -------------------- SAVE USER ROLE --------------------

    fun saveUserRole(
        role: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val user = auth.currentUser
        if (user == null) {
            onFailure(Exception("User not logged in"))
            return
        }

        val data = mutableMapOf<String, Any>("role" to role)
        user.email?.let { data["email"] = it }

        firestore.collection("users")
            .document(user.uid)
            .set(data, SetOptions.merge())
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener {
                it.printStackTrace()
                onFailure(it)
            }
    }

    /**
     * Explicit content type for uploads (Storage rules only accept images and PDFs).
     * Uses the picked file's MIME type when it is an image or PDF, otherwise [fallback].
     */
    private fun uploadMetadata(uri: Uri, fallback: String): com.google.firebase.storage.StorageMetadata {
        val mime = try {
            com.google.firebase.FirebaseApp.getInstance().applicationContext.contentResolver.getType(uri)
        } catch (e: Exception) {
            null
        }
        val type = if (mime != null && (mime.startsWith("image/") || mime == "application/pdf")) mime else fallback
        return com.google.firebase.storage.StorageMetadata.Builder().setContentType(type).build()
    }

    // -------------------- IMAGE UPLOAD --------------------

    fun uploadImage(
        uri: Uri,
        folder: String = "machines",
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val fileName = "${UUID.randomUUID()}.jpg"
        // Per-user path (machines/{uid}/...) so Storage rules can limit writes to the owner.
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onFailure(Exception("User not logged in"))
            return
        }
        val ref = storage.reference.child("$folder/$uid/$fileName")

        ref.putFile(uri, uploadMetadata(uri, "image/jpeg"))
            .continueWithTask { task ->
                if (!task.isSuccessful) throw task.exception ?: Exception("Upload failed")
                ref.downloadUrl
            }
            .addOnSuccessListener { downloadUrl ->
                onSuccess(downloadUrl.toString())
            }
            .addOnFailureListener {
                it.printStackTrace()
                onFailure(it)
            }
    }

    // -------------------- UPLOAD ANY FILE --------------------

    fun uploadFile(
        uri: Uri,
        folder: String = "rfq_files",
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val fileName = UUID.randomUUID().toString()
        // Per-user path (rfq_files/{uid}/...) so Storage rules can limit writes to the owner.
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onFailure(Exception("User not logged in"))
            return
        }
        val ref = storage.reference.child("$folder/$uid/$fileName")

        ref.putFile(uri, uploadMetadata(uri, "image/jpeg"))
            .continueWithTask { task ->
                if (!task.isSuccessful) throw task.exception ?: Exception("Upload failed")
                ref.downloadUrl
            }
            .addOnSuccessListener { downloadUrl ->
                onSuccess(downloadUrl.toString())
            }
            .addOnFailureListener {
                it.printStackTrace()
                onFailure(it)
            }
    }

    // -------------------- COMPANY DETAILS --------------------

    /**
     * Load the signed-in user's company details from users/{uid}.
     * Prefers the nested "company" map; falls back to the top-level fields written
     * at registration (companyName, city = map location, phone).
     */
    fun loadCompanyDetails(
        onResult: (CompanyDetails?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            onFailure(Exception("User not logged in"))
            return
        }

        firestore.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { doc ->
                @Suppress("UNCHECKED_CAST")
                val company = doc.get("company") as? Map<String, Any?> ?: emptyMap()
                fun pick(key: String, vararg fallbacks: String?): String {
                    val v = company[key] as? String
                    if (!v.isNullOrBlank()) return v
                    return fallbacks.firstOrNull { !it.isNullOrBlank() } ?: ""
                }

                // Registration stores the map-picked location in both "address" and "city".
                // Only treat top-level "address" as a street address if it differs from "city".
                val topAddress = doc.getString("address") ?: ""
                val topCity = doc.getString("city") ?: ""
                val streetAddress = if (topAddress.isNotBlank() && topAddress != topCity) topAddress else ""

                onResult(
                    CompanyDetails(
                        companyName = pick("companyName", doc.getString("companyName")),
                        location = pick("location", topCity, topAddress),
                        address = pick("address", streetAddress),
                        contact = pick("contact", doc.getString("contact"), doc.getString("phone")),
                        photoUrl = pick("photoUrl"),
                        certificateUrl = pick("certificateUrl"),
                        latitude = (company["latitude"] as? Number)?.toDouble() ?: doc.getDouble("latitude"),
                        longitude = (company["longitude"] as? Number)?.toDouble() ?: doc.getDouble("longitude")
                    )
                )
            }
            .addOnFailureListener {
                it.printStackTrace()
                onFailure(it)
            }
    }

    /**
     * Save company details to users/{uid} (merge, so role/email/etc. are kept).
     * Newly picked photo / certificate images are uploaded to Storage first under
     * companies/{uid}/photo_* and companies/{uid}/certificate_*; existing URLs are kept
     * when no new image was picked.
     */
    fun saveCompanyDetails(
        details: CompanyDetails,
        newPhotoUri: Uri?,
        newCertificateUri: Uri?,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            onFailure(Exception("User not logged in"))
            return
        }

        uploadCompanyAsset(newPhotoUri, userId, "photo", details.photoUrl, onFailure) { photoUrl ->
            uploadCompanyAsset(newCertificateUri, userId, "certificate", details.certificateUrl, onFailure) { certificateUrl ->

                val company = hashMapOf<String, Any>(
                    "companyName" to details.companyName,
                    "location" to details.location,
                    "address" to details.address,
                    "contact" to details.contact,
                    "photoUrl" to photoUrl,
                    "certificateUrl" to certificateUrl,
                    "updatedAt" to System.currentTimeMillis()
                )
                details.latitude?.let { company["latitude"] = it }
                details.longitude?.let { company["longitude"] = it }

                // Top-level companyName is what other screens read (e.g. supplier name on quotes).
                val data = hashMapOf<String, Any>(
                    "companyName" to details.companyName,
                    "company" to company
                )
                details.latitude?.let { data["latitude"] = it }
                details.longitude?.let { data["longitude"] = it }

                firestore.collection("users")
                    .document(userId)
                    .set(data, SetOptions.merge())
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener {
                        it.printStackTrace()
                        onFailure(it)
                    }
            }
        }
    }

    /** Upload to companies/{uid}/{prefix}_{uuid}.<ext>; passes [existingUrl] through when [uri] is null. */
    private fun uploadCompanyAsset(
        uri: Uri?,
        uid: String,
        prefix: String,
        existingUrl: String,
        onFailure: (Exception) -> Unit,
        onDone: (String) -> Unit
    ) {
        if (uri == null) {
            onDone(existingUrl)
            return
        }
        val ext = storageExtensionFor(uri)
        val ref = storage.reference.child("companies/$uid/${prefix}_${UUID.randomUUID()}.$ext")
        ref.putFile(uri, uploadMetadata(uri, if (ext == "pdf") "application/pdf" else "image/${if (ext == "jpg") "jpeg" else ext}"))
            .continueWithTask { task ->
                if (!task.isSuccessful) throw task.exception ?: Exception("Upload failed")
                ref.downloadUrl
            }
            .addOnSuccessListener { url -> onDone(url.toString()) }
            .addOnFailureListener {
                it.printStackTrace()
                onFailure(it)
            }
    }

    /** File extension for the Storage object, from the picked file's MIME type. */
    private fun storageExtensionFor(uri: Uri): String {
        val mime = try {
            com.google.firebase.FirebaseApp.getInstance().applicationContext
                .contentResolver.getType(uri)
        } catch (e: Exception) {
            null
        }
        return when (mime) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "application/pdf" -> "pdf"
            else -> "jpg"
        }
    }

    // -------------------- ADD MACHINE --------------------

    fun addMachine(
        data: Map<String, Any>,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userId = auth.currentUser?.uid

        if (userId == null) {
            onFailure(Exception("User not logged in"))
            return
        }

        val machineData = data.toMutableMap().apply {
            put("supplierId", userId)
            put("createdAt", System.currentTimeMillis())
            put("status", "available")
        }

        firestore.collection("machines")
            .add(machineData)
            .addOnSuccessListener { doc ->
                doc.update("id", doc.id)
                onSuccess()
            }
            .addOnFailureListener {
                it.printStackTrace()
                onFailure(it)
            }
    }

    // -------------------- COMBINED MACHINE UPLOAD --------------------

    fun uploadMachineWithImage(
        name: String,
        rate: String,
        utilization: String,

        machineType: String,

        xTravel: String,
        yTravel: String,
        zTravel: String,

        spindleTaper: String,
        controlSystem: String,
        axisCount: String,

        // HMC
        palletSize: String,
        numberOfPallets: String,
        bAxis: Boolean,
        bAxisDegree: String,

        // TURNING CENTRE
        maxTurningDiameter: String,
        maxTurningLength: String,
        chuckSize: String,
        spindleBore: String,
        spindleSpeed: String,

        imageUri: Uri,
        onSuccess: () -> Unit,
        onFailure: (Exception?) -> Unit,
        /** Type-specific specs for the newer machine types (VTL, Double Column VMC, Turnmill, Gear, Press). */
        extraSpecs: Map<String, Any> = emptyMap()
    ) = uploadMachineWithImages(
        name = name,
        rate = rate,
        utilization = utilization,
        machineType = machineType,
        xTravel = xTravel,
        yTravel = yTravel,
        zTravel = zTravel,
        spindleTaper = spindleTaper,
        controlSystem = controlSystem,
        axisCount = axisCount,
        palletSize = palletSize,
        numberOfPallets = numberOfPallets,
        bAxis = bAxis,
        bAxisDegree = bAxisDegree,
        maxTurningDiameter = maxTurningDiameter,
        maxTurningLength = maxTurningLength,
        chuckSize = chuckSize,
        spindleBore = spindleBore,
        spindleSpeed = spindleSpeed,
        imageUris = listOf(imageUri),
        onSuccess = onSuccess,
        onFailure = onFailure,
        extraSpecs = extraSpecs
    )

    /**
     * Uploads every photo in [imageUris] (in order, to machines/{uid}/{uuid}.jpg) and then creates
     * the machine document with imageUrls (all photos, cover first) and imageUrl / images
     * (the cover) so older readers keep working. If any upload fails, the photos already uploaded
     * in this attempt are deleted again and nothing is saved.
     */
    fun uploadMachineWithImages(
        name: String,
        rate: String,
        utilization: String,

        machineType: String,

        xTravel: String,
        yTravel: String,
        zTravel: String,

        spindleTaper: String,
        controlSystem: String,
        axisCount: String,

        // HMC
        palletSize: String,
        numberOfPallets: String,
        bAxis: Boolean,
        bAxisDegree: String,

        // TURNING CENTRE
        maxTurningDiameter: String,
        maxTurningLength: String,
        chuckSize: String,
        spindleBore: String,
        spindleSpeed: String,

        imageUris: List<Uri>,
        onSuccess: () -> Unit,
        onFailure: (Exception?) -> Unit,
        /** Type-specific specs for the newer machine types (VTL, Double Column VMC, Turnmill, Gear, Press). */
        extraSpecs: Map<String, Any> = emptyMap(),
        /** Called after each photo finishes uploading: (done, total). */
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ) {
        val userId = auth.currentUser?.uid

        if (userId == null) {
            onFailure(Exception("User not logged in"))
            return
        }

        uploadImagesInOrder(
            uris = imageUris,
            onProgress = onProgress,
            onSuccess = { uploadedUrls ->
                createMachineWithPhotoUrls(
                    name = name,
                    rate = rate,
                    utilization = utilization,
                    machineType = machineType,
                    xTravel = xTravel,
                    yTravel = yTravel,
                    zTravel = zTravel,
                    spindleTaper = spindleTaper,
                    controlSystem = controlSystem,
                    axisCount = axisCount,
                    palletSize = palletSize,
                    numberOfPallets = numberOfPallets,
                    bAxis = bAxis,
                    bAxisDegree = bAxisDegree,
                    maxTurningDiameter = maxTurningDiameter,
                    maxTurningLength = maxTurningLength,
                    chuckSize = chuckSize,
                    spindleBore = spindleBore,
                    spindleSpeed = spindleSpeed,
                    imageUrls = uploadedUrls,
                    extraSpecs = extraSpecs,
                    onSuccess = onSuccess,
                    onFailure = { e ->
                        deleteStorageFiles(uploadedUrls)
                        onFailure(e)
                    }
                )
            },
            onFailure = { e, failedIndex ->
                onFailure(
                    Exception(
                        "Couldn't upload photo $failedIndex of " +
                            (if (imageUris.size == 1) "1" else imageUris.size.toString()) +
                            ". Nothing was saved. " + (e.message ?: "Please check your connection and try again."),
                        e
                    )
                )
            }
        )
    }

    /** Creates a machine document whose photos are already uploaded (URLs in display order, cover first). */
    fun createMachineWithPhotoUrls(
        name: String,
        rate: String,
        utilization: String,

        machineType: String,

        xTravel: String,
        yTravel: String,
        zTravel: String,

        spindleTaper: String,
        controlSystem: String,
        axisCount: String,

        // HMC
        palletSize: String,
        numberOfPallets: String,
        bAxis: Boolean,
        bAxisDegree: String,

        // TURNING CENTRE
        maxTurningDiameter: String,
        maxTurningLength: String,
        chuckSize: String,
        spindleBore: String,
        spindleSpeed: String,

        imageUrls: List<String>,
        extraSpecs: Map<String, Any> = emptyMap(),
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            onFailure(Exception("User not logged in"))
            return
        }
        run {
                val imageUrl = imageUrls.firstOrNull().orEmpty()

                val machineData = hashMapOf(
                    "supplierId" to userId,
                    "name" to name,
                    "hourlyRate" to rate,
                    "utilization" to utilization,

                    "machineType" to machineType,

                    // Common Travel
                    "xTravel" to (xTravel.toIntOrNull() ?: 0),
                    "yTravel" to (yTravel.toIntOrNull() ?: 0),
                    "zTravel" to (zTravel.toIntOrNull() ?: 0),
                    //Common
                    "spindleTaper" to spindleTaper,
                    "controlSystem" to controlSystem,
                    "axisCount" to axisCount,
                    // HMC
                    "palletSize" to (palletSize.toIntOrNull() ?: 0),
                    "numberOfPallets" to (numberOfPallets.toIntOrNull() ?: 0),
                    "bAxis" to bAxis,
                    "bAxisDegree" to bAxisDegree,

                    // TURNING CENTRE
                    "maxTurningDiameter" to (maxTurningDiameter.toIntOrNull() ?: 0),
                    "maxTurningLength" to (maxTurningLength.toIntOrNull() ?: 0),
                    "chuckSize" to (chuckSize.toIntOrNull() ?: 0),
                    "spindleBore" to (spindleBore.toIntOrNull() ?: 0),
                    "spindleSpeed" to (spindleSpeed.toIntOrNull() ?: 0),

                    "imageUrl" to imageUrl,
                    "images" to imageUrls,
                    "imageUrls" to imageUrls,

                    "createdAt" to System.currentTimeMillis(),
                    "status" to "available"
                )
                machineData.putAll(extraSpecs)

                firestore.collection("machines")
                    .add(machineData)
                    .addOnSuccessListener { doc ->

                        doc.update("id", doc.id)

                        onSuccess()
                    }
                    .addOnFailureListener {
                        onFailure(it)
                    }
        }
    }

    // -------------------- SAVE RFQ --------------------

    fun saveRFQ(
        rfq: RFQ,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userId = auth.currentUser?.uid

        if (userId == null) {
            onFailure(Exception("User not logged in"))
            return
        }

        val docRef = firestore.collection("rfqs").document()

        val data = rfq.copy(
            id = docRef.id,
            userId = userId,
            timestamp = System.currentTimeMillis()
        )

        docRef.set(data)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener {
                it.printStackTrace()
                onFailure(it)
            }
    }


    // -------------------- SAVE QUOTE --------------------

    fun saveQuote(
        quoteData: Map<String, Any>,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val supplierId = auth.currentUser?.uid

        if (supplierId == null) {
            onFailure(Exception("User not logged in"))
            return
        }

        val docRef = firestore.collection("quotes").document()
        val quote = quoteData.toMutableMap().apply {
            put("id", docRef.id)
            put("supplierId", supplierId)
        }

        docRef.set(quote)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener {
                it.printStackTrace()
                onFailure(it)
            }
    }

    // -------------------- GET QUOTES FOR BUYER RFQ --------------------

    fun getQuotesForRFQ(
        rfqId: String,
        onResult: (List<com.example.cti_cart.data.model.Quote>) -> Unit,
        onFailure: (Exception) -> Unit = { onResult(emptyList()) }
    ) {
        val buyerId = auth.currentUser?.uid

        if (buyerId == null) {
            onFailure(Exception("User not logged in"))
            return
        }

        // Buyer can only query quotes belonging to their own RFQ.
        // This also satisfies the Firestore security rule:
        // buyerId == request.auth.uid
        firestore.collection("quotes")
            .whereEqualTo("rfqId", rfqId)
            .whereEqualTo("buyerId", buyerId)
            .get()
            .addOnSuccessListener { result ->
                val quotes = result.documents.mapNotNull { document ->
                    document.toObject(com.example.cti_cart.data.model.Quote::class.java)?.copy(
                        id = document.id
                    )
                }.sortedByDescending { it.createdAt }

                onResult(quotes)
            }
            .addOnFailureListener {
                it.printStackTrace()
                onFailure(it)
            }
    }

    // -------------------- UPDATE QUOTE STATUS --------------------

    fun updateQuoteStatus(
        quoteId: String,
        status: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        firestore.collection("quotes")
            .document(quoteId)
            .update(
                mapOf(
                    "status" to status,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener {
                it.printStackTrace()
                onFailure(it)
            }
    }

    // -------------------- GET MY QUOTES (REAL-TIME) --------------------

    fun listenToMyQuotes(
        onResult: (List<com.example.cti_cart.data.model.Quote>) -> Unit,
        onFailure: (Exception) -> Unit = {}
    ): ListenerRegistration? {
        val supplierId = auth.currentUser?.uid

        if (supplierId == null) {
            onFailure(Exception("User not logged in"))
            onResult(emptyList())
            return null
        }

        return firestore.collection("quotes")
            .whereEqualTo("supplierId", supplierId)
            .addSnapshotListener { result, error ->
                if (error != null) {
                    error.printStackTrace()
                    onFailure(error)
                    return@addSnapshotListener
                }

                val quotes = result?.documents?.mapNotNull { document ->
                    document.toObject(com.example.cti_cart.data.model.Quote::class.java)?.copy(
                        id = document.id
                    )
                }?.sortedByDescending { it.createdAt } ?: emptyList()

                onResult(quotes)
            }
    }

    // -------------------- GET MY RFQs --------------------

    fun getMyRFQs(
        onResult: (List<RFQ>) -> Unit
    ) {
        val userId = auth.currentUser?.uid
        Log.d("USER_CHECK", auth.currentUser?.uid ?: "NULL")
        if (userId == null) {
            onResult(emptyList())
            return
        }

        firestore.collection("rfqs")
            .whereEqualTo("userId", userId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { result ->
                val list = result.toObjects(RFQ::class.java)
                Log.d("RFQ_DATA", list.toString())
                onResult(list)
            }
            .addOnFailureListener {
                it.printStackTrace()
                onResult(emptyList())
            }
    }

    // -------------------- GET ALL MACHINES --------------------

    fun getAllMachines(
        onResult: (List<Map<String, Any>>) -> Unit
    ) {
        firestore.collection("machines")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { result ->
                val list = result.documents.mapNotNull { it.data }
                onResult(list)
            }
            .addOnFailureListener {
                it.printStackTrace()
                onResult(emptyList())
            }
    }

    // -------------------- GET SUPPLIER MACHINES --------------------

    fun getMachinesBySupplier(
        onResult: (List<Map<String, Any>>) -> Unit,
        onFailure: ((Exception) -> Unit)? = null
    ) {
        val userId = auth.currentUser?.uid

        if (userId == null) {
            onResult(emptyList())
            return
        }

        firestore.collection("machines")
            .whereEqualTo("supplierId", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { result ->
                // Make sure every machine carries its document id (older docs may lack the "id" field)
                val list = result.documents.mapNotNull { doc ->
                    doc.data?.toMutableMap()?.apply {
                        if ((this["id"] as? String).isNullOrEmpty()) this["id"] = doc.id
                    }
                }
                onResult(list)
            }
            .addOnFailureListener {
                it.printStackTrace()
                if (onFailure != null) onFailure(it) else onResult(emptyList())
            }
    }

    /**
     * Uploads [uris] one after another to machines/{uid}/{uuid}.jpg and returns the download URLs
     * in the same order. On the first failure the files uploaded so far are removed and [onFailure]
     * is called with the 1-based index of the photo that failed.
     */
    fun uploadImagesInOrder(
        uris: List<Uri>,
        onSuccess: (List<String>) -> Unit,
        onFailure: (Exception, failedIndex: Int) -> Unit,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ) {
        val urls = mutableListOf<String>()
        fun step(index: Int) {
            if (index >= uris.size) {
                onSuccess(urls.toList())
                return
            }
            uploadImage(
                uri = uris[index],
                onSuccess = { url ->
                    urls += url
                    onProgress(index + 1, uris.size)
                    step(index + 1)
                },
                onFailure = { e ->
                    deleteStorageFiles(urls)
                    onFailure(e, index + 1)
                }
            )
        }
        step(0)
    }

    /** Best-effort delete of Storage files by download URL (ignores files that are already gone). */
    fun deleteStorageFiles(urls: Collection<String>) {
        urls.filter { it.isNotBlank() }.distinct().forEach { url ->
            try {
                storage.getReferenceFromUrl(url).delete()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // -------------------- DELETE MACHINE --------------------

    fun deleteMachine(
        documentId: String,
        imageUrl: String?,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit,
        /** All photos of the machine (every one is removed from Storage). */
        imageUrls: List<String> = emptyList()
    ) {
        firestore.collection("machines")
            .document(documentId)
            .delete()
            .addOnSuccessListener {

                deleteStorageFiles(listOfNotNull(imageUrl) + imageUrls)

                onSuccess()
            }
            .addOnFailureListener {
                it.printStackTrace()
                onFailure(it)
            }
    }

    // -------------------- Get All RFQ's --------------------
    fun getAllRFQs(onResult: (List<RFQ>) -> Unit) {

        firestore.collection("rfqs")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { result ->

                val rfqs = result.documents.mapNotNull { document ->

                    document.toObject(RFQ::class.java)?.copy(
                        id = document.id
                    )
                }

                onResult(rfqs)
            }
            .addOnFailureListener {
                onResult(emptyList())
            }
    }

    // -------------------- SUPPLIER CERTIFICATES --------------------
    // Firestore: users/{uid}/certificates/{id}   Storage: companies/{uid}/certificates/{id}_*

    private fun certificatesCol(uid: String) =
        firestore.collection("users").document(uid).collection("certificates")

    private fun certificateFrom(doc: com.google.firebase.firestore.DocumentSnapshot): Certificate? {
        if (!doc.exists()) return null
        return Certificate(
            id = doc.id,
            name = doc.getString("name") ?: "",
            issuer = doc.getString("issuer") ?: "",
            expiryMillis = (doc.get("expiryMillis") as? Number)?.toLong(),
            fileUrl = doc.getString("fileUrl") ?: "",
            fileType = doc.getString("fileType") ?: "image",
            createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: 0L
        )
    }

    /** All certificates of the signed-in supplier, newest first. */
    fun getCertificates(
        onResult: (List<Certificate>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onFailure(Exception("User not logged in"))
            return
        }
        certificatesCol(uid).get()
            .addOnSuccessListener { snap ->
                val list = snap.documents.mapNotNull { certificateFrom(it) }
                    .sortedByDescending { it.createdAt }
                onResult(list)
            }
            .addOnFailureListener {
                it.printStackTrace()
                onFailure(it)
            }
    }

    fun getCertificate(
        certId: String,
        onResult: (Certificate?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onFailure(Exception("User not logged in"))
            return
        }
        certificatesCol(uid).document(certId).get()
            .addOnSuccessListener { onResult(certificateFrom(it)) }
            .addOnFailureListener {
                it.printStackTrace()
                onFailure(it)
            }
    }

    private fun certificateFileType(uri: Uri): String {
        val mime = try {
            com.google.firebase.FirebaseApp.getInstance().applicationContext.contentResolver.getType(uri)
        } catch (e: Exception) {
            null
        }
        return if (mime == "application/pdf" || uri.toString().endsWith(".pdf", ignoreCase = true)) "pdf" else "image"
    }

    /**
     * Create (certId == null) or update a certificate. When [newFileUri] is set the file is
     * uploaded first; on update the previous file is removed afterwards (best effort).
     */
    fun saveCertificate(
        certId: String?,
        name: String,
        issuer: String,
        expiryMillis: Long?,
        newFileUri: Uri?,
        existingFileUrl: String,
        existingFileType: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onFailure(Exception("User not logged in"))
            return
        }
        val docRef = if (certId == null) certificatesCol(uid).document() else certificatesCol(uid).document(certId)
        val id = docRef.id

        fun writeDoc(fileUrl: String, fileType: String) {
            val data = hashMapOf<String, Any?>(
                "name" to name,
                "issuer" to issuer,
                "expiryMillis" to expiryMillis,
                "fileUrl" to fileUrl,
                "fileType" to fileType
            )
            val task = if (certId == null) {
                data["createdAt"] = System.currentTimeMillis()
                docRef.set(data)
            } else {
                data["updatedAt"] = System.currentTimeMillis()
                docRef.set(data, SetOptions.merge())
            }
            task.addOnSuccessListener { onSuccess() }
                .addOnFailureListener {
                    it.printStackTrace()
                    onFailure(it)
                }
        }

        if (newFileUri == null) {
            writeDoc(existingFileUrl, existingFileType)
            return
        }

        val type = certificateFileType(newFileUri)
        val ext = if (type == "pdf") "pdf" else storageExtensionFor(newFileUri)
        val stamp = System.currentTimeMillis()
        val ref = storage.reference.child("companies/$uid/certificates/${id}_$stamp.$ext")
        val metadata = com.google.firebase.storage.StorageMetadata.Builder()
            .setContentType(if (type == "pdf") "application/pdf" else "image/$ext".replace("jpg", "jpeg"))
            .build()
        ref.putFile(newFileUri, metadata)
            .continueWithTask { task ->
                if (!task.isSuccessful) throw task.exception ?: Exception("Upload failed")
                ref.downloadUrl
            }
            .addOnSuccessListener { url ->
                if (certId != null && existingFileUrl.isNotBlank() && existingFileUrl != url.toString()) {
                    try {
                        storage.getReferenceFromUrl(existingFileUrl).delete()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                writeDoc(url.toString(), type)
            }
            .addOnFailureListener {
                it.printStackTrace()
                onFailure(it)
            }
    }

    /** Delete the certificate document and its Storage file (best effort). */
    fun deleteCertificate(
        cert: Certificate,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onFailure(Exception("User not logged in"))
            return
        }
        certificatesCol(uid).document(cert.id).delete()
            .addOnSuccessListener {
                if (cert.fileUrl.isNotBlank()) {
                    try {
                        storage.getReferenceFromUrl(cert.fileUrl).delete()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                onSuccess()
            }
            .addOnFailureListener {
                it.printStackTrace()
                onFailure(it)
            }
    }

    /**
     * One-time seed: if the supplier has no certificates yet and Company details has a
     * certificate image (company.certificateUrl), create a "Company certificate" entry.
     * The fixed document id "company_certificate" makes it idempotent, and the user-doc flag
     * certificatesSeeded stops it coming back after the supplier deletes that entry.
     */
    fun seedCompanyCertificateIfNeeded(
        existing: List<Certificate>,
        onDone: (created: Boolean) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null || existing.isNotEmpty()) {
            onDone(false)
            return
        }
        val userRef = firestore.collection("users").document(uid)
        userRef.get()
            .addOnSuccessListener { user ->
                if (user.getBoolean("certificatesSeeded") == true) {
                    onDone(false)
                    return@addOnSuccessListener
                }
                @Suppress("UNCHECKED_CAST")
                val company = user.get("company") as? Map<String, Any?> ?: emptyMap()
                val url = (company["certificateUrl"] as? String) ?: user.getString("certificateUrl") ?: ""
                if (url.isBlank()) {
                    onDone(false)
                    return@addOnSuccessListener
                }
                val isPdf = url.substringBefore('?').let {
                    try { java.net.URLDecoder.decode(it, "UTF-8") } catch (e: Exception) { it }
                }.endsWith(".pdf", ignoreCase = true)
                val data = hashMapOf<String, Any?>(
                    "name" to "Company certificate",
                    "issuer" to "",
                    "expiryMillis" to null,
                    "fileUrl" to url,
                    "fileType" to if (isPdf) "pdf" else "image",
                    "createdAt" to System.currentTimeMillis(),
                    "importedFromCompany" to true
                )
                certificatesCol(uid).document("company_certificate").set(data)
                    .addOnSuccessListener {
                        userRef.set(mapOf("certificatesSeeded" to true), SetOptions.merge())
                        onDone(true)
                    }
                    .addOnFailureListener {
                        it.printStackTrace()
                        onDone(false)
                    }
            }
            .addOnFailureListener {
                it.printStackTrace()
                onDone(false)
            }
    }
}