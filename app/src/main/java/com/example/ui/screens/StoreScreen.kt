package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalStrings
import com.example.model.AppLanguage
import com.example.model.CartLineItem
import com.example.model.Customer
import com.example.model.CustomerOrder
import com.example.model.FulfillmentType
import com.example.model.OrderPaymentStatus
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.ProductCategory
import com.example.model.ProductItem
import com.example.model.UserRole
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.IncomeEmeraldBg
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MorningAmber
import com.example.ui.theme.MorningAmberBg
import com.example.util.DairyFormat
import com.example.util.ImagePickerHelper
import com.example.util.VoiceMicButton
import com.example.viewmodel.DairyAppState

@Composable
fun StoreScreen(
    state: DairyAppState,
    cart: List<CartLineItem>,
    onSaveProduct: (ProductItem, Boolean) -> Unit,
    onDeleteProduct: (ProductItem) -> Unit,
    onAddToCart: (ProductItem) -> Unit,
    onUpdateCartQty: (String, Int) -> Unit,
    onPlaceOrder: (
        itemsSummary: String,
        totalAmount: Double,
        fulfillmentType: FulfillmentType,
        deliveryAddress: String,
        paymentMethod: PaymentMethod,
        paymentReference: String,
        notes: String,
        clearCartAfter: Boolean
    ) -> Unit,
    onUpdateOrderStatus: (orderId: String, status: OrderStatus, paymentStatus: OrderPaymentStatus?) -> Unit
) {
    val strings = LocalStrings.current
    val role = state.profile.userRole
    val isCustomer = role == UserRole.CUSTOMER
    val canManageProducts = role == UserRole.OWNER || (role == UserRole.STAFF && state.permissions.canManageProducts)

    var selectedTab by remember { mutableIntStateOf(0) }
    var categoryFilter by remember { mutableStateOf<ProductCategory?>(null) }
    var editingProduct by remember { mutableStateOf<Pair<Boolean, ProductItem?>>(false to null) }
    var pendingDeleteProduct by remember { mutableStateOf<ProductItem?>(null) }
    var directOrderProduct by remember { mutableStateOf<ProductItem?>(null) }
    var showCartCheckout by remember { mutableStateOf(false) }

    val cartTotalQty = cart.sumOf { it.quantity }
    val cartTotalAmount = cart.sumOf { it.lineTotal }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(strings.storeProductsTab, maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("${strings.storeOrdersTab} (${state.orders.size})", maxLines = 1) }
                )
                if (isCustomer) {
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("${strings.storeCartTab} ($cartTotalQty)", maxLines = 1) }
                    )
                }
            }
        }

        if (selectedTab == 0) {
            if (canManageProducts) {
                item {
                    Button(
                        onClick = { editingProduct = true to null },
                        modifier = Modifier.fillMaxWidth().testTag("store_add_product_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.addProduct)
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = categoryFilter == null,
                            onClick = { categoryFilter = null },
                            label = { Text(strings.filterAll) }
                        )
                    }
                    ProductCategory.entries.forEach { cat ->
                        item {
                            FilterChip(
                                selected = categoryFilter == cat,
                                onClick = { categoryFilter = cat },
                                label = { Text(strings.productCategoryLabel(cat)) }
                            )
                        }
                    }
                }
            }

            val visibleProducts = state.products.filter { prod ->
                (categoryFilter == null || prod.productCategory == categoryFilter) &&
                    (!isCustomer || prod.available)
            }

            if (visibleProducts.isEmpty()) {
                item { EmptyStateCard(Icons.Rounded.ShoppingBag, strings.noProductsMsg) }
            } else {
                items(visibleProducts, key = { it.id }) { prod ->
                    ProductStoreCard(
                        product = prod,
                        canManage = canManageProducts,
                        isCustomer = isCustomer,
                        onEdit = { editingProduct = true to prod },
                        onDelete = { pendingDeleteProduct = prod },
                        onAddToCart = { onAddToCart(prod) },
                        onOrderNow = { directOrderProduct = prod }
                    )
                }
            }
        } else if (selectedTab == 1) {
            if (state.orders.isEmpty()) {
                item { EmptyStateCard(Icons.Rounded.ReceiptLong, strings.noOrdersMsg) }
            } else {
                items(state.orders, key = { it.id }) { order ->
                    OrderHistoryCard(
                        order = order,
                        canManage = canManageProducts,
                        onStatusChange = { status, payStatus ->
                            onUpdateOrderStatus(order.id, status, payStatus)
                        }
                    )
                }
            }
        } else {
            if (cart.isEmpty()) {
                item { EmptyStateCard(Icons.Rounded.ShoppingCart, strings.cartEmpty) }
            } else {
                items(cart, key = { it.product.id }) { line ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(line.product.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${DairyFormat.formatMoney(line.product.price, strings.currencySymbol)} / ${line.product.unit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { onUpdateCartQty(line.product.id, -1) }) { Text("-") }
                                Text(
                                    line.quantity.toString(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedButton(onClick = { onUpdateCartQty(line.product.id, 1) }) { Text("+") }
                            }
                        }
                    }
                }
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.totalBilled, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                DairyFormat.formatMoney(cartTotalAmount, strings.currencySymbol),
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                item {
                    Button(
                        onClick = { showCartCheckout = true },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("cart_place_order_button")
                    ) {
                        Icon(Icons.Rounded.ShoppingBag, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.placeOrder)
                    }
                }
            }
        }
    }

    if (editingProduct.first) {
        ProductFormDialog(
            initial = editingProduct.second,
            customers = state.customers,
            language = state.language,
            onDismiss = { editingProduct = false to null },
            onSave = { prod ->
                onSaveProduct(prod, editingProduct.second != null)
                editingProduct = false to null
            }
        )
    }

    pendingDeleteProduct?.let { prod ->
        ConfirmDestructiveDialog(
            title = strings.delete,
            message = prod.name,
            confirmLabel = strings.delete,
            onConfirm = {
                onDeleteProduct(prod)
                pendingDeleteProduct = null
            },
            onDismiss = { pendingDeleteProduct = null }
        )
    }

    directOrderProduct?.let { prod ->
        OrderCheckoutDialog(
            itemsSummary = "${prod.name} x 1 (${prod.unit})",
            totalAmount = prod.price,
            deliveryPossible = prod.deliveryAvailable,
            defaultAddress = state.profile.address.ifBlank { state.myCustomerRecord?.address.orEmpty() },
            language = state.language,
            onDismiss = { directOrderProduct = null },
            onConfirm = { fulfillment, addr, method, ref, notes ->
                onPlaceOrder("${prod.name} x 1 (${prod.unit})", prod.price, fulfillment, addr, method, ref, notes, false)
                directOrderProduct = null
            }
        )
    }

    if (showCartCheckout && cart.isNotEmpty()) {
        val summary = cart.joinToString(", ") { "${it.product.name} x ${it.quantity}" }
        val deliveryPossible = cart.all { it.product.deliveryAvailable }
        OrderCheckoutDialog(
            itemsSummary = summary,
            totalAmount = cartTotalAmount,
            deliveryPossible = deliveryPossible,
            defaultAddress = state.profile.address.ifBlank { state.myCustomerRecord?.address.orEmpty() },
            language = state.language,
            onDismiss = { showCartCheckout = false },
            onConfirm = { fulfillment, addr, method, ref, notes ->
                onPlaceOrder(summary, cartTotalAmount, fulfillment, addr, method, ref, notes, true)
                showCartCheckout = false
                selectedTab = 1
            }
        )
    }
}

@Composable
private fun ProductStoreCard(
    product: ProductItem,
    canManage: Boolean,
    isCustomer: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddToCart: () -> Unit,
    onOrderNow: () -> Unit
) {
    val strings = LocalStrings.current
    val bitmap = remember(product.imageBase64) {
        ImagePickerHelper.decodeBase64ToImageBitmap(product.imageBase64)
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("product_card_${product.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = product.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Inventory2,
                            contentDescription = product.name,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(product.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(
                                strings.productCategoryLabel(product.productCategory),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (product.deliveryAvailable) IncomeEmeraldBg else MorningAmberBg
                        ) {
                            Text(
                                if (product.deliveryAvailable) strings.deliveryAvailableBadge else strings.pickupOnlyBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (product.deliveryAvailable) IncomeEmerald else MorningAmber,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (product.description.isNotBlank()) {
                        Text(
                            product.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        "${DairyFormat.formatMoney(product.price, strings.currencySymbol)} / ${product.unit}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (canManage || isCustomer) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isCustomer) {
                        OutlinedButton(onClick = onAddToCart, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.addToCart, maxLines = 1)
                        }
                        Button(onClick = onOrderNow, modifier = Modifier.weight(1f)) {
                            Text(strings.orderNow, maxLines = 1)
                        }
                    }
                    if (canManage) {
                        if (!product.available) {
                            Text(
                                strings.inactive,
                                style = MaterialTheme.typography.labelMedium,
                                color = ExpenseRose,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = ExpenseRose)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderHistoryCard(
    order: CustomerOrder,
    canManage: Boolean,
    onStatusChange: (OrderStatus, OrderPaymentStatus?) -> Unit
) {
    val strings = LocalStrings.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.customerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    DairyFormat.formatMoney(order.totalAmount, strings.currencySymbol),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        strings.orderStatusLabel(order.status),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    "${if (order.fulfillment == FulfillmentType.DELIVERY) strings.fulfillmentDelivery else strings.fulfillmentPickup} • ${strings.methodLabel(order.method)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (canManage && order.status != OrderStatus.COMPLETED && order.status != OrderStatus.CANCELLED) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (order.status == OrderStatus.PENDING) {
                        OutlinedButton(onClick = { onStatusChange(OrderStatus.CONFIRMED, null) }) {
                            Text(strings.orderConfirmed, maxLines = 1)
                        }
                    }
                    Button(onClick = { onStatusChange(OrderStatus.COMPLETED, OrderPaymentStatus.PAID) }) {
                        Text(strings.orderCompleted, maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductFormDialog(
    initial: ProductItem?,
    customers: List<Customer>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (ProductItem) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current

    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.productCategory ?: ProductCategory.OTHER) }
    var priceText by remember { mutableStateOf(initial?.price?.toString() ?: "") }
    var unit by remember { mutableStateOf(initial?.unit ?: "Kg") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var imageBase64 by remember { mutableStateOf(initial?.imageBase64 ?: "") }
    var available by remember { mutableStateOf(initial?.available ?: true) }
    var deliveryAvailable by remember { mutableStateOf(initial?.deliveryAvailable ?: true) }
    var visibleToAll by remember { mutableStateOf(initial?.isPublicToAllCustomers ?: true) }
    var selectedCustomerIds by remember {
        mutableStateOf((initial?.visibleToIds ?: emptyList()).filter { it != "ALL" }.toSet())
    }
    var err by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            ImagePickerHelper.uriToCompressedBase64(context, uri)?.let { encoded ->
                imageBase64 = encoded
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.addProduct else strings.editProduct, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (imageBase64.isBlank()) strings.pickPhoto else strings.changePhoto)
                }

                Text(strings.productCategory, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ProductCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(strings.productCategoryLabel(cat)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; err = null },
                    label = { Text(strings.productName) },
                    trailingIcon = {
                        VoiceMicButton(language, strings.productName, "prod_name_voice", { name = it })
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; err = null },
                        label = { Text(strings.productPrice) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text(strings.productUnit) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.productDescription) },
                    trailingIcon = {
                        VoiceMicButton(language, strings.productDescription, "prod_desc_voice", { description = it })
                    },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.availableToggle, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = available, onCheckedChange = { available = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.deliveryAvailableToggle, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = deliveryAvailable, onCheckedChange = { deliveryAvailable = it })
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = visibleToAll,
                        onClick = { visibleToAll = true },
                        label = { Text(strings.visibleToAll) }
                    )
                    if (customers.isNotEmpty()) {
                        FilterChip(
                            selected = !visibleToAll,
                            onClick = { visibleToAll = false },
                            label = { Text(strings.visibleToSelected) }
                        )
                    }
                }

                if (!visibleToAll && customers.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        customers.take(12).forEach { cust ->
                            val checked = cust.id in selectedCustomerIds
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        selectedCustomerIds = if (isChecked) selectedCustomerIds + cust.id else selectedCustomerIds - cust.id
                                    }
                                )
                                Text(cust.name, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                if (err != null) {
                    Text(err.orEmpty(), color = ExpenseRose, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val p = priceText.toDoubleOrNull()
                if (name.trim().isEmpty()) {
                    err = strings.errRequiredField
                } else if (p == null || p <= 0.0) {
                    err = strings.errInvalidNumber
                } else {
                    val visIds = if (visibleToAll || selectedCustomerIds.isEmpty()) listOf("ALL") else selectedCustomerIds.toList()
                    onSave(
                        (initial ?: ProductItem()).copy(
                            name = name.trim(),
                            category = category.name,
                            description = description.trim(),
                            price = p,
                            unit = unit.trim().ifBlank { "Unit" },
                            imageBase64 = imageBase64,
                            available = available,
                            deliveryAvailable = deliveryAvailable,
                            visibleToIds = visIds
                        )
                    )
                }
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun OrderCheckoutDialog(
    itemsSummary: String,
    totalAmount: Double,
    deliveryPossible: Boolean,
    defaultAddress: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (FulfillmentType, String, PaymentMethod, String, String) -> Unit
) {
    val strings = LocalStrings.current
    var fulfillment by remember { mutableStateOf(if (deliveryPossible) FulfillmentType.DELIVERY else FulfillmentType.PICKUP) }
    var address by remember { mutableStateOf(defaultAddress) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var reference by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.placeOrder, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(itemsSummary, style = MaterialTheme.typography.bodySmall)
                Text(
                    DairyFormat.formatMoney(totalAmount, strings.currencySymbol),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (deliveryPossible) {
                        FilterChip(
                            selected = fulfillment == FulfillmentType.DELIVERY,
                            onClick = { fulfillment = FulfillmentType.DELIVERY },
                            leadingIcon = { Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(strings.fulfillmentDelivery) }
                        )
                    }
                    FilterChip(
                        selected = fulfillment == FulfillmentType.PICKUP,
                        onClick = { fulfillment = FulfillmentType.PICKUP },
                        label = { Text(strings.fulfillmentPickup) }
                    )
                }

                if (fulfillment == FulfillmentType.DELIVERY) {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(strings.deliveryAddress) },
                        trailingIcon = {
                            VoiceMicButton(language, strings.deliveryAddress, "order_addr_voice", { address = it })
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(strings.paymentMethod, style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { m ->
                        item {
                            FilterChip(
                                selected = method == m,
                                onClick = { method = m },
                                label = { Text(strings.methodLabel(m)) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text(strings.referenceNumber) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesOptional) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(fulfillment, address.trim(), method, reference.trim(), notes.trim())
            }) { Text(strings.placeOrder) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
